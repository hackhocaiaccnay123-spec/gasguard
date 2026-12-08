package com.example.gasguard;

import java.util.Locale;

/** Một mẫu dữ liệu cảm biến (sau này do ESP32/Arduino gửi lên). */
public class SensorData {

    public enum Level { SAFE, WARNING, DANGER }

    // Ngưỡng cảnh báo — chỉnh lại theo cảm biến thật (MQ-2, MQ-5, DHT22, cảm biến lửa...)
    public static final float GAS_WARN = 300f,   GAS_DANGER = 600f;   // ppm
    public static final float TEMP_WARN = 45f,   TEMP_DANGER = 60f;   // °C
    public static final float SMOKE_WARN = 40f,  SMOKE_DANGER = 70f;  // %

    public final float gasPpm, tempC, smokePct;
    public final boolean flame;

    public SensorData(float gasPpm, float tempC, float smokePct, boolean flame) {
        this.gasPpm = gasPpm;
        this.tempC = tempC;
        this.smokePct = smokePct;
        this.flame = flame;
    }

    public Level level() {
        if (flame || gasPpm >= GAS_DANGER || tempC >= TEMP_DANGER || smokePct >= SMOKE_DANGER)
            return Level.DANGER;
        if (gasPpm >= GAS_WARN || tempC >= TEMP_WARN || smokePct >= SMOKE_WARN)
            return Level.WARNING;
        return Level.SAFE;
    }

    /** Nguy cơ cháy (lửa / nhiệt / khói) hay chỉ là rò rỉ gas. */
    public boolean isFire() {
        return flame || tempC >= TEMP_DANGER || smokePct >= SMOKE_DANGER;
    }

    /** Mô tả nguyên nhân đang kích hoạt cảnh báo. */
    public String reason() {
        Level lv = level();
        if (lv == Level.SAFE) return "Mọi chỉ số trong ngưỡng an toàn";
        boolean d = lv == Level.DANGER;
        StringBuilder sb = new StringBuilder();
        if (flame) add(sb, "Phát hiện lửa");
        if (gasPpm >= (d ? GAS_DANGER : GAS_WARN))
            add(sb, String.format(Locale.US, "Gas %.0f ppm", gasPpm));
        if (tempC >= (d ? TEMP_DANGER : TEMP_WARN))
            add(sb, String.format(Locale.US, "Nhiệt độ %.1f °C", tempC));
        if (smokePct >= (d ? SMOKE_DANGER : SMOKE_WARN))
            add(sb, String.format(Locale.US, "Khói %.0f%%", smokePct));
        return sb.toString();
    }

    private static void add(StringBuilder sb, String s) {
        if (sb.length() > 0) sb.append(" • ");
        sb.append(s);
    }
}
