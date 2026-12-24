# Design System — Prussian Archive & Brass Index

## Mode & Scene

- **Surface Mode**: `Operate` (ứng dụng quản lý thư viện & cổng bạn đọc dùng hằng ngày).
- **Physical Scene**: Bàn làm việc thư viện học thuật ban ngày — ánh sáng tự nhiên rõ ràng, người dùng cần đọc bảng dữ liệu dài, đối chiếu mã ISBN, ngày hẹn trả, hàng đợi và phê duyệt nhanh không mỏi mắt.

## Color Architecture

| Token | Hex | Vai trò |
|---|---|---|
| `--bg-canvas` | `#F4F6F9` | Nền vùng làm việc chính (cool slate paper) |
| `--bg-surface` | `#FFFFFF` | Bề mặt bảng, panel, drawer |
| `--bg-surface-muted` | `#EEF2F6` | Bề mặt phụ, header bảng, chip lọc |
| `--bg-shell` | `#0F1E2E` | Thanh điều hướng Prussian Navy (committed shell) |
| `--bg-shell-hover` | `#182B3F` | Trạng thái hover trên rail điều hướng |
| `--bg-shell-active` | `#1E3A5F` | Mục đang chọn trên rail điều hướng |
| `--border-subtle` | `#DCE2EA` | Đường phân tách 1px sắc nét |
| `--border-strong` | `#BFC9D6` | Viền input & phân tách bảng |
| `--text-primary` | `#111827` | Văn bản chính |
| `--text-secondary` | `#475569` | Nhãn phụ, metadata |
| `--text-muted` | `#64748B` | Chú thích, placeholder |
| `--accent-primary` | `#1D4ED8` | Hành động chính (Cobalt Archive Blue) |
| `--accent-primary-hover` | `#1E40AF` | Hover hành động chính |
| `--accent-brass` | `#B45309` | Điểm nhấn đặt giữ chỗ / cảnh báo ưu tiên (Archival Brass) |
| `--state-success` | `#15803D` | Đã trả, đã duyệt, đã thanh toán |
| `--state-warning` | `#B45309` | Chờ duyệt, sắp đến hạn, giữ chỗ |
| `--state-danger` | `#B91C1C` | Quá hạn, mất sách, khoản phạt chưa đóng |
| `--state-info` | `#0369A1` | Đang mượn, thông tin hệ thống |

## Typography

- **Primary UI Sans**: `'Source Sans 3'`, system-ui, -apple-system, sans-serif (tỷ lệ step chặt `1.15`, cố định theo `rem`, tối ưu tiếng Việt).
- **Data / Monospace**: `'JetBrains Mono'`, ui-monospace, monospace — chỉ dùng cho mã ISBN, `#ID` phiếu, ngày tháng và chỉ số `tabular-nums`.

## Component & Layout Grammar

- **App Shell**: Sidebar Prussian Navy cố định (`248px`, thu gọn thành drawer trên mobile) + Topbar mảnh (`64px`) chứa tiêu đề ngữ cảnh, badge vai trò, Notification Center popover (`position: fixed` / portal-safe) và thông tin phiên.
- **No Nested Card Slop**: Bề mặt phân tách bằng đường viền 1px (`--border-subtle`) và khoảng thở rõ ràng thay vì lồng thẻ đổ bóng nặng.
- **Signature Move — Catalog Strip & Availability Meter**: Mỗi đầu sách hiển thị mã ISBN monospace, thanh tỷ lệ bản còn/tổng (`availableQuantity / quantity`) và nút hành động thích ứng theo tồn kho ("Yêu cầu mượn" hoặc "Đặt giữ chỗ").
- **Progressive Disclosure**: Xem chi tiết sách & thao tác mượn/đặt chỗ mở qua Side Drawer trượt mượt (`200ms cubic-bezier(0.16, 1, 0.3, 1)`); bảng hỗ trợ Skeleton loading khi fetch dữ liệu.
