package com.example.gasguard;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.slider.Slider;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String CHANNEL_ID = "gas_alert";
    private static final int RED = 0xFFC62828, ORANGE = 0xFFEF6C00, GREEN = 0xFF2E7D32;

    // Đổi sang class đọc ESP32 thật sau này (xem SensorSource)
    private final SimulatedSensorSource sim = new SimulatedSensorSource();

    private GaugeView gauge;
    private LineChartView chart;
    private MaterialCardView cardStatus;
    private TextView tvStatus, tvDetail, tvTemp, tvSmoke, tvFlame;
    private LinearLayout logContainer;
    private Slider slider;
    private MaterialButton btnMute;

    private SensorData.Level lastLevel = null;
    private boolean muted = false, blink = false;
    private ToneGenerator tone;
    private Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        gauge = findViewById(R.id.gauge);
        chart = findViewById(R.id.chart);
        cardStatus = findViewById(R.id.cardStatus);
        tvStatus = findViewById(R.id.tvStatus);
        tvDetail = findViewById(R.id.tvDetail);
        tvTemp = findViewById(R.id.tvTemp);
        tvSmoke = findViewById(R.id.tvSmoke);
        tvFlame = findViewById(R.id.tvFlame);
        logContainer = findViewById(R.id.logContainer);
        slider = findViewById(R.id.slider);
        btnMute = findViewById(R.id.btnMute);

        createChannel();
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        try {
            tone = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
        } catch (RuntimeException e) {
            tone = null;
        }

        findViewById(R.id.btnNormal).setOnClickListener(v -> scenario(SimulatedSensorSource.Scenario.NORMAL, 80));
        findViewById(R.id.btnLeak).setOnClickListener(v -> scenario(SimulatedSensorSource.Scenario.LEAK, 750));
        findViewById(R.id.btnFire).setOnClickListener(v -> scenario(SimulatedSensorSource.Scenario.FIRE, 450));
        slider.addOnChangeListener((s, value, fromUser) -> {
            if (fromUser) sim.setManualGas(value);
        });
        btnMute.setOnClickListener(v -> {
            muted = !muted;
            btnMute.setText(muted ? "🔕 Âm thanh & rung: TẮT" : "🔔 Âm thanh & rung: BẬT");
            if (muted) {
                if (tone != null) tone.stopTone();
                if (vibrator != null) vibrator.cancel();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        sim.start(this::onData);
    }

    @Override
    protected void onStop() {
        super.onStop();
        sim.stop();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tone != null) tone.release();
    }

    private void scenario(SimulatedSensorSource.Scenario s, float sliderValue) {
        sim.setScenario(s);
        slider.setValue(sliderValue);
    }

    /** Nhận 1 mẫu dữ liệu mới → cập nhật toàn bộ giao diện + cảnh báo. */
    private void onData(SensorData d) {
        SensorData.Level lv = d.level();

        gauge.setValue(d.gasPpm);
        chart.add(d.gasPpm);

        tvTemp.setText(String.format(Locale.US, "%.1f °C", d.tempC));
        tvTemp.setTextColor(colorFor(d.tempC, SensorData.TEMP_WARN, SensorData.TEMP_DANGER));
        tvSmoke.setText(String.format(Locale.US, "%.0f %%", d.smokePct));
        tvSmoke.setTextColor(colorFor(d.smokePct, SensorData.SMOKE_WARN, SensorData.SMOKE_DANGER));
        tvFlame.setText(d.flame ? "CÓ LỬA" : "Không");
        tvFlame.setTextColor(d.flame ? RED : GREEN);

        String title = renderStatus(d, lv);

        if (lv != lastLevel) {
            if (lastLevel == null) {
                addLog("Bắt đầu giám sát (chế độ mô phỏng)", GREEN);
            } else {
                addLog(title + " — " + d.reason(), levelColor(lv));
            }
            if (lv == SensorData.Level.DANGER) notifyDanger(title, d.reason());
            lastLevel = lv;
        }

        if (lv == SensorData.Level.DANGER && !muted) alarm();
    }

    private String renderStatus(SensorData d, SensorData.Level lv) {
        int bg, fg;
        String title;
        switch (lv) {
            case DANGER:
                blink = !blink;
                bg = blink ? 0xFFC62828 : 0xFF8E0000;
                fg = 0xFFFFFFFF;
                title = d.isFire() ? "🔥 BÁO CHÁY!" : "💨 RÒ RỈ GAS NGUY HIỂM!";
                break;
            case WARNING:
                bg = 0xFFFFF3CD; fg = 0xFF5D4037;
                title = "⚠️ CẢNH BÁO";
                break;
            default:
                bg = 0xFFE8F5E9; fg = 0xFF1B5E20;
                title = "✅ AN TOÀN";
        }
        cardStatus.setCardBackgroundColor(bg);
        tvStatus.setText(title);
        tvStatus.setTextColor(fg);
        tvDetail.setText(d.reason());
        tvDetail.setTextColor(fg);
        return title;
    }

    private void alarm() {
        if (tone != null) tone.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 500);
        if (vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }

    private void addLog(String msg, int color) {
        TextView t = new TextView(this);
        String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        t.setText(time + "  " + msg);
        t.setTextColor(color);
        t.setTextSize(13);
        t.setPadding(0, 6, 0, 6);
        logContainer.addView(t, 0);
        if (logContainer.getChildCount() > 30) {
            logContainer.removeViewAt(logContainer.getChildCount() - 1);
        }
    }

    private static int colorFor(float v, float warn, float danger) {
        return v >= danger ? RED : v >= warn ? ORANGE : GREEN;
    }

    private static int levelColor(SensorData.Level lv) {
        return lv == SensorData.Level.DANGER ? RED : lv == SensorData.Level.WARNING ? ORANGE : GREEN;
    }

    private void createChannel() {
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Cảnh báo gas / cháy",
                NotificationManager.IMPORTANCE_HIGH);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    @SuppressLint("MissingPermission")
    private void notifyDanger(String title, String text) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        PendingIntent pi = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        NotificationManagerCompat.from(this).notify(1, n);
    }
}
