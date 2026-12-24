# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

- **Độc giả (`USER`)**: Sinh viên, giảng viên, người đọc tìm kiếm sách theo nhiều tiêu chí, gửi yêu cầu mượn trực tuyến, theo dõi hạn trả, gia hạn sách, đặt giữ chỗ theo hàng đợi FIFO khi sách hết, xem khoản phạt và nhận thông báo hệ thống.
- **Thủ thư (`LIBRARIAN`)**: Nhân sự vận hành quầy thư viện — duyệt/từ chối yêu cầu mượn, tạo phiếu mượn trực tiếp, xác nhận trả sách, xử lý báo mất, theo dõi hàng đợi giữ chỗ, thu/miễn giảm tiền phạt và quản lý danh mục sách/tác giả/thể loại.
- **Quản trị viên (`ADMIN`)**: Quản lý tài khoản và phân quyền (`ADMIN`, `LIBRARIAN`, `USER`), giám sát nhật ký hệ thống (`audit_logs`) và toàn bộ số liệu vận hành.

## Product Purpose

Số hóa trọn vẹn vòng đời lưu thông tài liệu của một thư viện học thuật (từ tìm kiếm đa điều kiện → gửi yêu cầu / đặt chỗ → kiểm tra hạn mức & khóa quá hạn → duyệt xuất kho an toàn đa luồng → gia hạn → trả sách / tính phạt → kiểm toán), thay thế quy trình ghi chép rời rạc hoặc CRUD đơn thuần.

## Positioning

Không chỉ là bảng danh sách CRUD: hệ thống thực thi đầy đủ quy tắc nghiệp vụ thư viện (quota 5 cuốn, chặn mượn khi có sách quá hạn hoặc nợ phạt, giữ chỗ FIFO tự động kích hoạt khi có bản trả, khóa dữ liệu chống race condition, nhật ký kiểm toán và phân quyền 3 vai trò rõ ràng).

## Operating Context

- Giao diện làm việc (`Operate` mode) sử dụng hằng ngày trên desktop tại quầy thủ thư và laptop/mobile của sinh viên trong môi trường thư viện đại học.
- Yêu cầu khả năng quét thông tin nhanh, phân biệt rõ trạng thái phiếu mượn/giữ chỗ/phạt, thao tác an toàn không nhầm lẫn.

## Capabilities and Constraints

- Xác thực JWT Access + Refresh Token (tự động làm mới phiên khi 401), đăng ký công khai luôn mặc định vai trò `USER`.
- Tìm kiếm sách phân trang phía server (`GET /books/paged`) kết hợp từ khóa (tên, ISBN, NXB, tác giả), tác giả, thể loại, trạng thái còn bản và sắp xếp.
- Thông báo có cấu trúc theo `type` và `referenceId`, dẫn trực tiếp tới nghiệp vụ tương ứng (không parse chuỗi văn bản).
- Dữ liệu hiển thị hoàn toàn lấy từ API backend thực tế; không bịa số liệu giả.

## Brand Commitments

- **Tên gọi**: Thư Viện Bách Khoa — Hệ thống Quản lý Lưu thông & Học liệu (`Bách Khoa Library Portal`).
- **Tài sản giữ lại**: Logo trường tại `frontend/src/assets/images/logo-hust-vector-01.jpg` khi phù hợp, ưu tiên biểu trưng vector đồng nhất nét trên giao diện làm việc.

## Product Principles

1. **Rõ ràng trạng thái là trên hết**: Mọi bản ghi lưu thông phải thể hiện rõ trạng thái hiện tại và hành động hợp lệ tiếp theo.
2. **Thao tác theo vai trò**: Giao diện tự thích nghi theo `USER`, `LIBRARIAN`, `ADMIN` — người dùng không bao giờ thấy nút bấm dẫn tới lỗi 403.
3. **Phản hồi có trách nhiệm**: Mọi trạng thái loading (skeleton), rỗng (empty state hướng dẫn bước tiếp), và lỗi nghiệp vụ (quota, quá hạn, nợ phạt) đều hiển thị rõ nguyên nhân và cách xử lý.
4. **Dòng chảy công việc ít ngắt quãng**: Dùng side-drawer và thao tác nội dòng cho chi tiết/duyệt nhanh, chỉ dùng modal khi cần xác nhận rủi ro hoặc nhập lý do.

## Accessibility & Inclusion

- Độ tương phản văn bản tối thiểu 4.5:1 trên nền sáng và nền tối của thanh điều hướng.
- Hỗ trợ điều hướng bàn phím đầy đủ (`focus-visible` rõ nét), nhãn tiếng Việt nhất quán, số liệu dạng `tabular-nums` dễ đối chiếu.
