# VĨ LƯƠNG BUSINESS — Báo cáo sửa lỗi Preview (21/12/2026)

## Nguồn và phạm vi
Nguồn sửa là ZIP Preview do người dùng cung cấp: `VILUONG_BUSINESS_AI_STUDIO_SOURCE_2026-12-21.zip`. Đây là dự án web Preview, giao diện và phần lớn logic nằm trong `index.html`. ZIP gốc **không có** Android native Java/Kotlin, `android/`, Gradle wrapper/build scripts hoặc GitHub Actions workflow. Vì vậy bản bàn giao này là ZIP mã nguồn Preview đã chỉnh, **không phải APK Android**.

## Các mục đã sửa trong mã
1. Gỡ riêng thanh header trên cùng theo yêu cầu trước đó.
2. Thay nhãn demo sai lệch bằng trạng thái Preview rõ ràng.
3. Căn lại khoảng trống đầu trang sau khi bỏ header.
4. Gỡ handler của nút header đã bỏ.
5. Sửa lỗi null khi cuộn sau khi gỡ header.
6. Bỏ cập nhật nút header không còn tồn tại.
7. Chuẩn hóa tiêu đề trang.
8. Xóa 4 khách mẫu được nạp khi khởi động.
9. Bỏ danh sách kho mẫu trên Dashboard.
10. Xóa 3 máy mẫu khỏi dữ liệu kho ban đầu.
11. Xóa đơn mẫu được nạp cứng.
12. Xóa thông báo và giao dịch mẫu ban đầu.
13. Không tự thêm liên hệ giả vào bộ chọn khách hàng.
14. Xóa phụ kiện mẫu và sửa lỗi truy cập MACH[0] khi kho trống.
15. Xóa 8 lịch sử thông báo mẫu và 4 nội dung thử nhanh.
16. Xóa danh sách ứng dụng cài đặt giả.
17. Không tự bật chọn app đọc thông báo giả.
18. Sửa quét ứng dụng để không tự báo số lượng giả.
19. Không tự bật đọc thông báo khi chưa có Notification Access.
20. Vô hiệu hóa handler đầu tiên sinh giao dịch Zalo giả.
21. Không đọc nội dung thông báo dựng sẵn khi bấm mô phỏng.
22. Ngăn handler cuối cùng nạp tin thử vào lịch sử.
23. Vô hiệu hóa handler clone từng sinh thêm giao dịch cọc giả.
24. Đổi nút mô phỏng thành nút thông tin giới hạn.
25. Bỏ các chip sinh thông báo mẫu trong lịch sử.
26. Xóa card test nhanh có giao dịch và lỗi 429 giả.
27. Gỡ fallback định vị trả tọa độ TP.HCM giả.
28. Ngừng sinh kết quả xổ số ngẫu nhiên và chuyển sang tra cứu ngoài.
29. Thay QR giả bằng thông báo chưa cấu hình VietQR.
30. Sửa nhãn QR trong phiếu tạo đơn.
31. Dừng thanh tiến trình nhạc giả và không giả trạng thái đang phát.
32. Ngăn trình phát nhạc tự báo phát khi chỉ có vl:// demo.
33. Khóa nút Play nhạc khi nguồn chỉ là vl:// giả.
34. Không bật trạng thái phát khi chọn bài trong danh sách nhạc.
35. Ngăn trình phát video tự báo đang phát khi không có media source.
36. Khóa nút Play video giả trong player riêng.
37. Không bật tiến trình video giả khi chọn clip.
38. Không phát cảnh báo thời tiết cố định giả.
39. Không tự đánh dấu gói TTS hoặc quyền Android đã có.
40. Ngăn giả báo tải voice package thành công.
41. Ngăn giả lập cấp quyền hệ thống.
42. Ngăn báo đăng nhập Google giả.
43. Ngăn báo sao lưu Google Drive giả.
44. Ngăn báo khôi phục Google Drive giả.
45. Sửa popup gợi ý nhập hàng: tự ẩn sau 5 giây, nút X và Đóng hủy timer.
46. Tắt chế độ dữ liệu và AI mock toàn diện.
47. Thay trạng thái Mock trên Dashboard bằng nhãn dữ liệu đã nhập.
48. Gỡ nút nạp lại dữ liệu mẫu khỏi Dashboard.
49. Gỡ handler nút nạp lại dữ liệu mẫu.
50. Gỡ banner AI Mock và nút nạp dữ liệu giả.
51. Ngừng tự nạp 10 khách, 10 kho, 7 đơn và thông báo giả khi mở app.
52. Bổ sung safe-area và đo visualViewport để nâng thanh nhập khi bàn phím mở.

## Nghiệp vụ được giữ lại
- Giữ nguyên cấu trúc 9 tab, giao diện Liquid Glass hiện có, form tạo đơn, luồng lưu đơn, công nợ, khách hàng, thêm/sửa/xóa máy và kho.
- Chỉ bỏ những dữ liệu mẫu/handler tạo dữ liệu giả; không xóa các hàm CRUD nghiệp vụ chính.
- Bổ sung tự đóng popup gợi ý nhập hàng sau 5 giây; nút đóng vẫn đóng ngay.

## Kiểm tra đã thực hiện
- `node --check` cho mọi inline JavaScript trong `index.html`: đạt.
- Kiểm tra các anchor nghiệp vụ chính (`addMach`, `renderOrders`, `saveOrder`, `addPend`, `renderHist`): còn nguyên.
- Kiểm tra ZIP CRC sau khi đóng gói: đạt.
- So sánh cấu trúc tệp với ZIP gốc: giữ nguyên bộ 13 file nguồn và thêm báo cáo này.
- Chưa chạy trình duyệt thật, chưa build APK, chưa chạy trên HONOR/Android, chưa kiểm thử giao diện bằng thiết bị.

## Các chức năng chưa thể coi là đã hoàn thành
- Đọc thông báo thật / quét ứng dụng: cần `NotificationListenerService`, `PackageManager`, quyền hệ thống và module Android native. Preview hiện không còn tạo danh sách/app/tin nhắn giả.
- Wake-word nền, chạy trên màn hình khóa, TTS nữ miền Nam, MediaSession/ phát nhạc nền và điều khiển media hệ thống: cần Java/Kotlin service, engine giọng nói và kiểm thử thiết bị.
- Nhạc/video thật: danh mục cũ còn một số mục `vl://` demo; các nút phát đã bị chặn để không hiển thị đang phát khi không có URL media thật. Chưa tích hợp nguồn nhạc/video hợp pháp.
- Google Drive: OAuth và Drive API chưa có, nên các nút không còn giả báo đăng nhập/sao lưu/khôi phục thành công. Sao lưu JSON trong trình duyệt vẫn là chức năng cục bộ riêng.
- Thời tiết và xổ số: chưa kết nối API/dữ liệu chính thức; cảnh báo mẫu và số xổ số ngẫu nhiên đã bị ngừng.
- VietQR: chưa có cấu hình ngân hàng/số tài khoản; mã QR giả đã được thay bằng trạng thái chưa cấu hình.
- In Bluetooth/Wi-Fi: bản Preview web không có Android Bluetooth native; chưa xác minh quét/in máy in thật.
- Không có backend/database đồng bộ trong ZIP nguồn. Dữ liệu nhập trong Preview chưa được nâng cấp thành đồng bộ cloud hay cơ sở dữ liệu Android.

**Kết luận kiểm thử:** chỉ xác nhận được cú pháp JavaScript và tính toàn vẹn ZIP. Không tuyên bố APK build thành công hoặc những dịch vụ Android đã chạy thật.

## File đã thay đổi
- `index.html`
- `FIX_REPORT.md` (báo cáo này)


## Bổ sung sau lượt rà soát cuối
53. Vô hiệu hóa bộ đếm và nút Play của mini-player cũ để không bật trạng thái phát nhạc/video giả.
54. Sửa đường lệnh trợ lý mở nhạc/phim: chỉ chọn nội dung và nói rõ thiếu URL nguồn, không báo “đang phát”.
55. Vô hiệu hóa bộ sinh số xổ số giả ở cả hai luồng mã cũ; cả hai luồng đều chỉ mở tra cứu ngoài khi chưa có nguồn dữ liệu.
56. Bỏ hai bản ghi tải về mẫu (ảnh minh họa và audio `vl://`) khỏi trạng thái mặc định.
57. Ngăn tải lại WAV giả và ngăn tải manifest JSON giả dưới tên video.
58. Tắt nút âm mẫu tổng hợp; không tạo WAV giả từ một tần số thử.
59. Ngăn nút “Nghe nền” đánh dấu đang chạy khi không có nguồn audio thật / Android foreground service.
60. Đổi nút quét máy in thành thông báo giới hạn Preview; không liệt kê máy in mẫu và không báo gửi lệnh in giả.
61. Để nút “Nguồn thông báo” có thể bấm và giải thích rõ yêu cầu NotificationListenerService + Notification Access.
62. Bổ sung thông báo đúng trạng thái cho QR trong form thanh toán, không gắn nhãn QR mẫu như QR thanh toán thật.
63. Cập nhật mô tả trang Preview để không quảng bá dữ liệu demo là dữ liệu thật.

## Kiểm tra bổ sung và giới hạn
- Kiểm tra cú pháp lại sau lượt sửa cuối: cả 3 khối `<script>` trong `index.html` đều qua `node --check`.
- Đã xác nhận các điểm vào nghiệp vụ `saveOrder`, `renderOrders`, `renderKhoList`, `addMach` và `renderDashboard` vẫn có trong mã.
- Đã thử mở bằng Chromium headless để smoke-test DOM, nhưng tiến trình bị timeout trong môi trường chạy (không tạo được DOM dump). Vì vậy **không tính đây là kiểm thử trình duyệt đạt**.
- Không có `node_modules` trong ZIP và không cài được phụ thuộc trong môi trường hiện tại; chưa xác nhận `vite build` hoặc `tsc --noEmit`.
- Không có thư mục `android/`, tệp Gradle, workflow GitHub Actions hay native source trong ZIP gốc; không thể kiểm tra/build APK hoặc GitHub Actions từ gói này.
- Chưa kiểm thử trên điện thoại HONOR/Android thật. Các yêu cầu về native notification, app package scan, wake-word, TTS voice selection, foreground media, Bluetooth printing, Drive OAuth và permission flows vẫn cần triển khai native/API rồi thử thiết bị.
