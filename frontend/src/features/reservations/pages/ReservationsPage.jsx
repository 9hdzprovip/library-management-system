import { useCallback, useEffect, useState } from 'react';
import { BookmarkCheck } from 'lucide-react';
import reservationApi from '../../../api/reservationApi';
import Button from '../../../components/common/Button/Button';
import { EmptyState, TableSkeleton } from '../../../components/common/Feedback/Feedback';
import StatusBadge from '../../../components/common/StatusBadge/StatusBadge';
import { formatDateTime } from '../../../utils/formatDate';
import { getSession, isStaffRole } from '../../../utils/session';

const TABS = [
  { key: '', label: 'Tất cả' },
  { key: 'WAITING', label: 'Đang chờ' },
  { key: 'READY_FOR_PICKUP', label: 'Sẵn sàng nhận' },
  { key: 'FULFILLED', label: 'Đã nhận' },
  { key: 'EXPIRED', label: 'Hết hạn' },
  { key: 'CANCELLED', label: 'Đã hủy' },
];

function ReservationsPage() {
  const { role } = getSession();
  const isStaff = isStaffRole(role);

  const [items, setItems] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const loadReservations = useCallback(async () => {
    try {
      setLoading(true);
      setError('');
      const data = isStaff
        ? await reservationApi.getAll(statusFilter || undefined)
        : await reservationApi.getMy();
      const list = Array.isArray(data) ? data : [];
      setItems(!isStaff && statusFilter ? list.filter((i) => i.status === statusFilter) : list);
    } catch (err) {
      setError(err?.message || 'Không thể tải danh sách đặt giữ chỗ.');
    } finally {
      setLoading(false);
    }
  }, [isStaff, statusFilter]);

  useEffect(() => {
    const timer = setTimeout(() => {
      loadReservations();
    }, 0);
    return () => clearTimeout(timer);
  }, [loadReservations]);

  async function handleCancel(item) {
    try {
      setError('');
      await reservationApi.cancel(item.id);
      setFeedback(`Đã hủy lượt giữ chỗ #${item.id} cho sách "${item.bookTitle}".`);
      await loadReservations();
    } catch (err) {
      setError(err?.message || 'Không thể hủy đặt giữ chỗ.');
    }
  }

  return (
    <section className="page-shell">
      <header className="page-header">
        <div>
          <h1 className="page-header__title">
            {isStaff ? 'Hàng đợi Đặt giữ chỗ (FIFO)' : 'Danh sách Đặt giữ chỗ của tôi'}
          </h1>
          <p className="page-header__subtitle">
            Khi sách hết bản trên kệ được hoàn trả, hệ thống tự động giữ bản cho độc giả đứng đầu hàng đợi trong 48 giờ.
          </p>
        </div>
      </header>

      <div className="tab-strip">
        {TABS.map((t) => (
          <button
            key={t.key || 'ALL'}
            type="button"
            className={`tab-strip__btn ${statusFilter === t.key ? 'tab-strip__btn--active' : ''}`}
            onClick={() => setStatusFilter(t.key)}
          >
            {t.label}
          </button>
        ))}
      </div>

      {feedback && <div className="alert-banner alert-banner--success">{feedback}</div>}
      {error && <div className="alert-banner alert-banner--error">{error}</div>}

      {loading ? (
        <TableSkeleton rows={5} columns={isStaff ? 7 : 6} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={BookmarkCheck}
          title="Chưa có lượt đặt giữ chỗ nào"
          description="Khi gặp đầu sách đã hết bản (0 bản còn), bạn có thể bấm Đặt giữ chỗ trong trang chi tiết sách."
        />
      ) : (
        <div className="data-table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Mã</th>
                {isStaff && <th>Độc giả</th>}
                <th>Tài liệu</th>
                <th>Vị trí hàng đợi</th>
                <th>Trạng thái</th>
                <th>Hạn nhận sách</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {items.map((item) => (
                <tr key={item.id}>
                  <td className="mono">#{item.id}</td>
                  {isStaff && (
                    <td>
                      <strong>{item.fullName || item.username}</strong>
                      <div className="text-muted mono" style={{ fontSize: '0.78rem' }}>
                        @{item.username}
                      </div>
                    </td>
                  )}
                  <td>
                    <strong>{item.bookTitle}</strong>
                    <div className="text-muted mono" style={{ fontSize: '0.76rem' }}>
                      Đặt lúc: {formatDateTime(item.createdAt)}
                    </div>
                  </td>
                  <td className="mono">
                    {item.queuePosition ? `#${item.queuePosition}` : '—'}
                  </td>
                  <td>
                    <StatusBadge status={item.status} />
                  </td>
                  <td className="mono">{formatDateTime(item.expiresAt)}</td>
                  <td>
                    {(item.status === 'WAITING' || item.status === 'READY_FOR_PICKUP') && (
                      <Button size="sm" variant="secondary" onClick={() => handleCancel(item)}>
                        Hủy giữ chỗ
                      </Button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

export default ReservationsPage;
