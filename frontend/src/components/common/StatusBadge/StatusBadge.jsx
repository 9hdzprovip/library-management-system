import './StatusBadge.css';

const STATUS_MAP = {
  PENDING: { label: 'Chờ duyệt', tone: 'warning' },
  BORROWED: { label: 'Đang mượn', tone: 'info' },
  RETURNED: { label: 'Đã trả', tone: 'success' },
  OVERDUE: { label: 'Quá hạn', tone: 'danger' },
  REJECTED: { label: 'Từ chối', tone: 'neutral' },
  CANCELLED: { label: 'Đã hủy', tone: 'neutral' },
  LOST: { label: 'Báo mất', tone: 'danger' },
  WAITING: { label: 'Đang xếp hàng', tone: 'warning' },
  READY_FOR_PICKUP: { label: 'Sẵn sàng nhận', tone: 'success' },
  FULFILLED: { label: 'Đã nhận sách', tone: 'info' },
  EXPIRED: { label: 'Hết hạn giữ', tone: 'neutral' },
  UNPAID: { label: 'Chưa đóng', tone: 'danger' },
  PAID: { label: 'Đã thanh toán', tone: 'success' },
  WAIVED: { label: 'Miễn giảm', tone: 'neutral' },
  ADMIN: { label: 'Quản trị viên', tone: 'info' },
  LIBRARIAN: { label: 'Thủ thư', tone: 'warning' },
  USER: { label: 'Độc giả', tone: 'neutral' },
};

function StatusBadge({ status, labelOverride }) {
  const key = String(status || '').toUpperCase();
  const entry = STATUS_MAP[key] || { label: status || '—', tone: 'neutral' };
  return (
    <span className={`status-badge status-badge--${entry.tone}`}>
      {labelOverride || entry.label}
    </span>
  );
}

export default StatusBadge;
