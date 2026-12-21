# Bản vá bố cục tab Trợ lý – 21/12/2026

## Phản ánh từ ảnh thiết bị
- Khối ghi chú Preview tạo khoảng trống lớn phía trên tab Trợ lý.
- Thẻ trợ lý và quả cầu micro quá cao.
- Thanh nhập lệnh nổi chồng lên các chip gợi ý; cần đưa thanh nhập lên cao hơn và chừa vùng cuộn bên dưới.

## File thay đổi
- `index.html`: thêm CSS override riêng cho `body.tro` bằng style `vl-assistant-layout-fix-20261221`.

## Thay đổi
- Ẩn ghi chú Preview chỉ khi đang ở tab Trợ lý; các tab khác không đổi.
- Giảm padding đầu vùng cuộn của tab Trợ lý để đẩy nội dung lên cao.
- Thu gọn chiều cao vùng quả cầu micro từ 210px xuống khoảng 112–150px tùy chiều cao màn hình.
- Thu gọn khoảng cách trong thẻ trợ lý.
- Nâng thanh nhập lệnh nổi lên thêm khoảng 62px ở màn hình thông thường; màn hình thấp dùng khoảng cách riêng.
- Tăng padding cuối vùng cuộn để danh sách gợi ý có thể cuộn qua khỏi thanh nhập, không bị che.
- Có tính đến safe-area và bàn phím qua `visualViewport`.

## Kiểm tra
- 3 inline JavaScript blocks: `node --check` PASS.
- `tools/android_preflight.py`: PASS.
- Chưa chạy Vite/Gradle hoặc kiểm tra trực tiếp trên điện thoại; vị trí cuối cùng cần xác nhận trên máy thật vì WebView/OEM có thể báo safe-area và viewport khác nhau.
