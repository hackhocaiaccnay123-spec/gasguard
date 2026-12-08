package com.example.gasguard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/** Biểu đồ đường đơn giản: 40 mẫu gas gần nhất + 2 đường ngưỡng. */
public class LineChartView extends View {

    private static final int N = 40;
    private static final float MAX = 1000f;

    private final float[] data = new float[N];
    private int count = 0;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint warn = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint danger = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public LineChartView(Context c) { this(c, null); }

    public LineChartView(Context c, AttributeSet a) {
        super(c, a);
        float d = getResources().getDisplayMetrics().density;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(2.5f * d);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setColor(0xFF1565C0);
        dot.setColor(0xFF1565C0);
        for (Paint p : new Paint[]{warn, danger}) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.2f * d);
            p.setPathEffect(new DashPathEffect(new float[]{12, 10}, 0));
        }
        warn.setColor(0xFFFFB300);
        danger.setColor(0xFFE53935);
    }

    public void add(float v) {
        if (count < N) {
            data[count++] = v;
        } else {
            System.arraycopy(data, 1, data, 0, N - 1);
            data[N - 1] = v;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float pad = 8 * d;
        float w = getWidth(), top = pad, bottom = getHeight() - pad;
        c.drawLine(pad, y(SensorData.GAS_WARN, top, bottom), w - pad, y(SensorData.GAS_WARN, top, bottom), warn);
        c.drawLine(pad, y(SensorData.GAS_DANGER, top, bottom), w - pad, y(SensorData.GAS_DANGER, top, bottom), danger);
        if (count < 2) return;

        path.reset();
        float lx = 0, ly = 0;
        for (int i = 0; i < count; i++) {
            lx = pad + (w - 2 * pad) * i / (N - 1);
            ly = y(data[i], top, bottom);
            if (i == 0) path.moveTo(lx, ly); else path.lineTo(lx, ly);
        }
        c.drawPath(path, line);
        c.drawCircle(lx, ly, 4 * d, dot);
    }

    private static float y(float v, float top, float bottom) {
        return bottom - (bottom - top) * Math.min(v, MAX) / MAX;
    }
}
