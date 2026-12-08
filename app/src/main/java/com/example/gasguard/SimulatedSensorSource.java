package com.example.gasguard;

import android.os.Handler;
import android.os.Looper;

import java.util.Random;

/** Giả lập cảm biến: giá trị tiến dần về mục tiêu + nhiễu ngẫu nhiên. */
public class SimulatedSensorSource implements SensorSource {

    public enum Scenario { NORMAL, LEAK, FIRE }

    private static final long INTERVAL_MS = 800;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private Listener listener;
    private boolean running;

    private float gas = 80, temp = 29, smoke = 5;
    private float tGas = 80, tTemp = 29, tSmoke = 5;
    private boolean flame;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            gas   += (tGas - gas) * 0.30f + (rnd.nextFloat() - 0.5f) * 12f;
            temp  += (tTemp - temp) * 0.15f + (rnd.nextFloat() - 0.5f) * 0.4f;
            smoke += (tSmoke - smoke) * 0.25f + (rnd.nextFloat() - 0.5f) * 2f;
            gas = clamp(gas, 0, 1000);
            temp = clamp(temp, 15, 120);
            smoke = clamp(smoke, 0, 100);
            if (listener != null) listener.onData(new SensorData(gas, temp, smoke, flame));
            handler.postDelayed(this, INTERVAL_MS);
        }
    };

    public void setScenario(Scenario s) {
        switch (s) {
            case LEAK: tGas = 750; tTemp = 30; tSmoke = 10; flame = false; break;
            case FIRE: tGas = 450; tTemp = 85; tSmoke = 90; flame = true;  break;
            default:   tGas = 80;  tTemp = 29; tSmoke = 5;  flame = false; break;
        }
    }

    /** Người dùng tự kéo thanh trượt để chỉnh nồng độ gas. */
    public void setManualGas(float ppm) {
        tGas = ppm;
        tTemp = 29; tSmoke = 5; flame = false;
    }

    @Override
    public void start(Listener l) {
        if (running) return;
        listener = l;
        running = true;
        handler.post(tick);
    }

    @Override
    public void stop() {
        running = false;
        handler.removeCallbacks(tick);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
