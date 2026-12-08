# GasGuard – app Android (Java) giám sát gas & cháy nổ (bản demo giao diện)

Mở thư mục này bằng Android Studio (Hedgehog trở lên, JDK 17) → Sync → Run.

- Dữ liệu hiện là GIẢ LẬP (SimulatedSensorSource). Dùng nút "Rò rỉ gas / Cháy / Bình thường" hoặc thanh trượt để thử.
- Ngưỡng cảnh báo: SensorData.java (gas 300/600 ppm, nhiệt 45/60 °C, khói 40/70 %, lửa = nguy hiểm).
- Khi có phần cứng: viết class implements SensorSource (HTTP/MQTT/Bluetooth từ ESP32), thay `sim` trong MainActivity.
  Khung JSON gợi ý: {"gas":123.0,"temp":30.5,"smoke":8.0,"flame":false}

## Không muốn cài Android Studio?
Đẩy cả thư mục này lên một repo GitHub (kể cả thư mục .github) → tab Actions → "Build APK" → tải file
app-debug.apk ở mục Artifacts → cài lên điện thoại, hoặc upload lên appetize.io để chạy thử trong trình duyệt.
