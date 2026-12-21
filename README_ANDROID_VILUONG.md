# VĨ LƯƠNG BUSINESS — Android bổ sung từ AI Studio Preview

## Nguyên tắc

- Giữ nguyên bố cục, CSS, màu sắc, các tab và vị trí nút của `index.html` hiện tại.
- Không thay package: `com.viluong.ai.business`.
- Android native mới được thêm dưới `android/`; cầu nối web/native nằm ở `public/vl-native.js`.
- Cầu nối native dùng `WebViewCompat.addWebMessageListener` giới hạn origin `https://appassets.androidplatform.net`, không phơi `addJavascriptInterface` cho các website bên ngoài trong tab Web.

## Build APK trên GitHub Actions

Workflow: `.github/workflows/android-apk.yml`

1. Đưa toàn bộ nội dung ZIP lên repository GitHub.
2. Mở tab **Actions**.
3. Chọn **Build VILUONG BUSINESS APK**.
4. Chọn **Run workflow**.
5. Khi workflow thành công, mở artifact `VILUONG_BUSINESS_DEBUG_APK` để tải `app-debug.apk`.

Workflow tự chạy `bun install --frozen-lockfile`, `bun run build`, cài Android SDK 36 và chạy Gradle 8.13.

## Chức năng native đã bổ sung trong mã nguồn

- Nhận diện lệnh tiếng Việt qua Android Speech Recognizer; yêu cầu chế độ offline ưu tiên, nhưng khả năng offline phụ thuộc engine và gói ngôn ngữ đã cài.
- Android TextToSpeech, chọn engine Google TTS hoặc Samsung TTS nếu thiết bị đã cài; giọng tiếng Việt offline cần voice data tiếng Việt. TTS đám mây Vbee/FPT/Viettel chưa tích hợp vì cần tài khoản/API riêng.
- Gemini online dùng model `gemini-3.8-flash` khi người dùng tự nhập API key vào ô hiện có. Key chỉ dùng trong bộ nhớ lúc app chạy, không ghi cứng vào source. Câu lệnh thiết bị cơ bản chạy bằng local router không cần Gemini key.
- Notification Listener đọc thông báo được Android cung cấp, lọc theo danh sách app người dùng chọn, xếp hàng khi app chưa mở. Người dùng phải tự bật Notification Access; ứng dụng không thể tự cấp quyền.
- Media foreground service phát URL âm thanh HTTPS thật, có thông báo điều khiển tạm dừng/tiếp tục/dừng và quản lý audio focus.
- Video HTML5 trong app; yêu cầu Picture-in-Picture khi rời app trong lúc video đang phát, tùy hỗ trợ WebView/thiết bị.
- Điều khiển đèn pin (quyền Camera), âm lượng media, Không làm phiền (quyền Notification Policy), độ sáng (quyền Modify System Settings), cảm biến tiệm cận, báo thức, hẹn giờ, mở ứng dụng, gọi số qua trình gọi điện.
- Mở trang cài đặt tương ứng cho Wi-Fi, Bluetooth, GPS, dữ liệu di động, hotspot, máy bay, pin, âm thanh, màn hình, bảo mật, quyền ứng dụng và trợ lý mặc định.
- Cấp quyền từng mục trong màn hình Cài đặt; trạng thái được đọc lại khi quay về ứng dụng.
- Công tắc giao diện: trợ lý, TTS, cảm biến bỏ túi, âm ting, lắc gọi trợ lý, log, hiệu ứng kính, tự ẩn thanh tab và cho phép phát media nền có xử lý riêng.

## Lệnh giọng nói đã có bộ định tuyến cục bộ

- `Bật trợ lý` / `Tắt trợ lý`
- `Bật đọc thông báo` / `Tắt đọc thông báo` / `Đọc thông báo mới`
- `Bật đèn pin` / `Tắt đèn pin`
- `Tăng âm lượng` / `Giảm âm lượng` / `Âm lượng 40%`
- `Độ sáng 60%` / `Tăng độ sáng` / `Giảm độ sáng`
- `Bật Wi-Fi` / `Tắt Wi-Fi`, `Bật Bluetooth`, `Bật định vị` — mở bảng cài đặt để người dùng xác nhận
- `Bật Không làm phiền` / `Tắt Không làm phiền`
- `Mở cài đặt pin`, `Mở cài đặt âm thanh`, `Mở cài đặt màn hình`
- `Mở Zalo`, `Mở Messenger`, `Mở Chrome`, `Mở camera`
- `Gọi 090...`
- `Đặt báo thức lúc 7:30`, `Hẹn giờ 5 phút`
- Các câu hỏi tự do chuyển sang Gemini nếu người dùng đã nhập API key.

## Giới hạn Android cần biết

Android không cho ứng dụng bên thứ ba âm thầm bật/tắt Wi-Fi, Bluetooth, dữ liệu di động, GPS, chế độ máy bay hoặc mọi thiết lập hệ thống. App mở bảng cài đặt để người dùng xác nhận. Đèn pin, âm lượng, TTS và một số quyền khác có thể điều khiển trực tiếp sau khi cấp quyền.

Không có quyền hệ thống/firmware thì không thể biến app thành trợ lý luôn nghe từ khóa như Gemini/Google Assistant khi màn hình khóa. Bản này dùng nút nghe và Android Speech Recognizer; `EXTRA_PREFER_OFFLINE` chỉ là yêu cầu ưu tiên, không bảo đảm engine nhận giọng offline.

Nhạc nền chỉ phát được khi có URL HTTPS trực tiếp, không DRM và định dạng Android MediaPlayer hỗ trợ. Các track `vl://` trong Preview là dữ liệu mẫu, không phải file nhạc thật. Video PiP cũng cần URL video hợp lệ. Không tự tạo nguồn phim/nhạc.

Google Drive và Google Calendar vẫn chưa có OAuth client; nút tương ứng không còn báo giả là đã đăng nhập/đồng bộ.

## Kiểm thử

- Đã kiểm tra cú pháp JavaScript bằng `node --check` cho các script inline và `public/vl-native.js`.
- Đã kiểm tra XML manifest/resources và JSON package.
- Chưa thể chạy Vite/Gradle build thực tế trong môi trường hiện tại vì không có Bun, Gradle hoặc Android SDK cài sẵn và môi trường không tải dependencies được. GitHub Actions được bổ sung để thực hiện build trên runner có SDK.
- Chưa kiểm thử trên điện thoại thật; quyền OEM (đặc biệt tự khởi chạy/chạy nền), giọng TTS và Speech Recognizer cần xác nhận trên máy thực tế.


## Automated preflight

GitHub Actions runs `python3 tools/android_preflight.py` before installing web
dependencies. It checks required source files, Android XML, notification listener
declarations, the previously reported invalid resource attribute, the two Java
symbols involved in the earlier compiler errors, and parity between JavaScript
bridge calls and the native dispatcher. The workflow then verifies that Vite
actually emitted both `dist/index.html` and `dist/vl-native.js` before Gradle.

A passing preflight is a static check, not a substitute for the Gradle build or
testing on a physical phone. The APK is considered built only if the workflow
successfully creates and uploads `app-debug.apk`.


## Fix for stale GitHub repository resource (2026-12-21)

Some earlier repository checkouts can still contain the obsolete file
`android/app/src/main/res/xml/notification_listener_config.xml`, even when
that file is absent from a newly uploaded ZIP. The GitHub workflow now removes
that exact obsolete filename immediately after checkout. The Python preflight
also performs the same cleanup as a second guard before parsing Android XML.
This deletes only the obsolete resource file; it does not remove or disable
`NotificationReaderService.java`, its AndroidManifest service declaration, or
the notification listener permission binding.
