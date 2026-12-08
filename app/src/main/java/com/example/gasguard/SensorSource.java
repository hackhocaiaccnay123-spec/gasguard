package com.example.gasguard;

/**
 * Nguồn dữ liệu cảm biến. Hiện dùng SimulatedSensorSource (giả lập).
 *
 * Khi có phần cứng, viết thêm 1 class implements SensorSource (Wi-Fi HTTP/MQTT, Bluetooth...)
 * rồi thay trong MainActivity — giao diện giữ nguyên. Gợi ý khung JSON ESP32 gửi lên:
 *   {"gas":123.0,"temp":30.5,"smoke":8.0,"flame":false}
 * Nhớ gọi Listener.onData() trên main thread (runOnUiThread / Handler).
 */
public interface SensorSource {

    interface Listener {
        void onData(SensorData data);
    }

    void start(Listener listener);

    void stop();
}
