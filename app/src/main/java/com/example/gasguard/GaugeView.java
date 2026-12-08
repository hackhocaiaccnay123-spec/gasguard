package com.example.gasguard;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.Locale;

/** Đồng hồ cung tròn hiển thị nồng độ gas (0–1000 ppm) với 3 vùng xanh / vàng / đỏ. */
public class GaugeView extends View {

    private static final float START = 150f, SWEEP = 240f, MAX = 1000f;

    private final Paint zone = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint big = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private float shown = 0f;
    private ValueAnimator anim;

    public GaugeView(Context c) { this(c, null); }

    public GaugeView(Context c, AttributeSet a) {
        super(c, a);
        zone.setStyle(Paint.Style.STROKE);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        big.setTextAlign(Paint.Align.CENTER);
        big.setFakeBoldText(true);
        small.setTextAlign(Paint.Align.CENTER);
        small.setColor(0xFF607D8B);
    }

    public void setValue(float v) {
        v = Math.max(0f, Math.min(MAX, v));
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(shown, v);
        anim.setDuration(500);
        anim.addUpdateListener(a -> {
            shown = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float stroke = Math.min(w, h) * 0.09f;
        float r = Math.min(w, h) / 2f - stroke;
        float cx = w / 2f, cy = h / 2f;
        box.set(cx - r, cy - r, cx + r, cy + r);

        zone.setStrokeWidth(stroke);
        drawZone(c, 0, SensorData.GAS_WARN, 0xFF66BB6A);
        drawZone(c, SensorData.GAS_WARN, SensorData.GAS_DANGER, 0xFFFFCA28);
        drawZone(c, SensorData.GAS_DANGER, MAX, 0xFFEF5350);

        int color = shown >= SensorData.GAS_DANGER ? 0xFFC62828
                : shown >= SensorData.GAS_WARN ? 0xFFEF6C00 : 0xFF2E7D32;
        arc.setColor(color);
        arc.setStrokeWidth(stroke);
        float sweep = SWEEP * shown / MAX;
        if (sweep > 0.5f) c.drawArc(box, START, sweep, false, arc);

        small.setTextSize(r * 0.17f);
        c.drawText("Nồng độ khí gas", cx, cy - r * 0.35f, small);
        big.setColor(color);
        big.setTextSize(r * 0.55f);
        c.drawText(String.format(Locale.US, "%.0f", shown), cx, cy + r * 0.2f, big);
        small.setTextSize(r * 0.2f);
        c.drawText("ppm", cx, cy + r * 0.5f, small);
    }

    private void drawZone(Canvas c, float from, float to, int color) {
        zone.setColor(color);
        zone.setAlpha(70);
        c.drawArc(box, START + SWEEP * from / MAX, SWEEP * (to - from) / MAX, false, zone);
    }
}
