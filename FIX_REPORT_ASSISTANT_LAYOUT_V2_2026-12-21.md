# Báo cáo sửa bố cục Trợ lý – 21/12/2026 (v2)

## Nguyên nhân được xác định trong mã gốc
- `#main` có padding-top 68px; dòng `.note` Preview nằm ở đầu luồng nội dung.
- Thẻ trợ lý dùng `.orbwrap` cao 210px.
- Thanh nhập `#cbar` được đặt fixed cách đáy 128px và che phần chip khi nội dung chưa cuộn.
- Bản vá trước chỉ thêm một style override nhưng không xác nhận trạng thái runtime trên điện thoại; ảnh mới vẫn còn dòng `.note`, chứng tỏ phiên bản đang chạy chưa nhận bản vá đó.

## File thay đổi
- `index.html`

## Cách sửa v2
- Sửa trực tiếp hàm `go(id)` để khi chuyển vào tab Trợ lý, áp dụng style inline `!important` lên đúng phần tử runtime, không phụ thuộc chỉ vào một CSS selector.
- Ẩn dòng `.note` trong tab Trợ lý; khôi phục khi rời tab.
- Giảm padding-top `#main` xuống safe-area + 8px.
- Thu gọn thẻ trợ lý, vùng `.orbwrap` còn 104–124px và quả cầu micro còn 112px.
- Nâng thanh nhập lên: bottom 210px (174px khi màn hình thấp), có cộng safe-area và keyboard inset.
- Tăng padding dưới vùng cuộn để có không gian cuộn chip, tránh bị thanh nhập cố định che.
- Khi rời tab Trợ lý, dọn các inline styles để các tab khác giữ nguyên bố cục ban đầu.

## Kiểm tra
- Cú pháp các script inline: PASS.
- `public/vl-native.js` qua `node --check`: PASS.
- Android preflight: PASS.
- Android XML parse: PASS.
- Kiểm tra các selector/handler layout có trong DOM: PASS.
- Chưa chạy build Vite/Gradle và chưa cài lên điện thoại HONOR. Không tuyên bố đã xác nhận hình ảnh sau cài đặt.
