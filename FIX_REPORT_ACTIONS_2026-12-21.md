# Báo cáo sửa lỗi GitHub Actions – 21/12/2026

## Lỗi xác nhận từ log Actions
`Verify source before build` thất bại với:
`Error: index.html does not load public/vl-native.js`

## Nguyên nhân
- `tools/android_preflight.py` yêu cầu `index.html` nạp `./vl-native.js`.
- `public/vl-native.js` đã tồn tại trong ZIP và workflow kiểm tra `dist/vl-native.js`, nhưng `index.html` không có thẻ script nạp bridge.
- Vì preflight chạy trước `bun install` và `bun run build`, job dừng tại đây; các bước cài dependencies, build web, Gradle và upload APK không được chạy.

## Sửa đổi
- `index.html`: thêm `<script src="./vl-native.js"></script>` ngay sau thẻ viewport trong `<head>`.
- Giữ nguyên `public/vl-native.js`, Android bridge, package `com.viluong.ai.business` và workflow hiện có.
- Loại bỏ `android/app/src/main/res/xml/notification_listener_config.xml` lỗi thời; workflow và preflight vốn đã chủ động xóa đúng file này trước khi build.

## Kiểm tra sau sửa
- `python3 tools/android_preflight.py`: PASS (exit code 0).
- `node --check public/vl-native.js`: PASS.
- Android XML: 2 file còn lại, parse PASS.
- YAML workflow: parse PASS; job `build-apk` tồn tại.
- Preflight xác nhận đủ file Android bắt buộc và parity giữa method gọi từ JS bridge với dispatcher trong `MainActivity.java`.

## Chưa xác minh
- Không có Bun, Gradle hoặc Android SDK trong môi trường kiểm tra hiện tại; do đó chưa chạy `bun install`, `bun run build`, `gradle assembleDebug`.
- Chưa có kết quả chạy Actions sau khi sửa; chưa thể khẳng định APK đã build/upload thành công.
