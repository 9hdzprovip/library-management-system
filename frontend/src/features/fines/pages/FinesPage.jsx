import { useCallback, useEffect, useState } from 'react';
import { Receipt } from 'lucide-react';
import fineApi from '../../../api/fineApi';
import Button from '../../../components/common/Button/Button';
import { EmptyState, TableSkeleton } from '../../../components/common/Feedback/Feedback';
import StatusBadge from '../../../components/common/StatusBadge/StatusBadge';
import { formatCurrencyVND, formatDateTime } from '../../../utils/formatDate';
import { getSession, isAdminRole, isStaffRole } from '../../../utils/session';

const FINE_TABS = [
  { key: '', label: 'Tất cả' },
  { key: 'UNPAID', label: 'Chưa đóng' },
  { key: 'PAID', label: 'Đã thanh toán' },
  { key: 'WAIVED', label: 'Miễn giảm' },
];

function FinesPage() {
  const { role, username } = getSession();
  const isStaff = isStaffRole(role);
  const isAdmin = isAdminRole(role);

  const [fines, setFines] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const loadFines = useCallback(async () => {
    try {
      setLoading(true);
      setError('');
      const data = isStaff ? await fineApi.getAll(statusFilter || undefined) : await fineApi.getMy();
      const list = Array.isArray(data) ? data : [];
      setFines(!isStaff && statusFilter ? list.filter((f) => f.status === statusFilter) : list);
    } catch (err) {
      setError(err?.message || 'Không thể tải danh sách khoản phạt.');
    } finally {
      setLoading(false);
    }
  }, [isStaff, statusFilter]);

  useEffect(() => {
    const timer = setTimeout(() => {
      loadFines();
    }, 0);
    return () => clearTimeout(timer);
  }, [loadFines]);

  async function handleAction(fn, message) {
    try {
      setError('');
      await fn();
      setFeedback(message);
      await loadFines();
    } catch (err) {
      setError(err?.message || 'Không thể xử lý khoản phạt.');
    }
  }

  return (
    <section className="page-shell">
      <header className="page-header">
        <div>
          <h1 className="page-header__title">
            {isStaff ? 'Quản lý Khoản phạt quá hạn & Báo mất' : 'Khoản phạt của tôi'}
          </h1>
          <p className="page-header__subtitle">
            Phí phạt được tính tự động khi trả sách trễ hạn (5.000 ₫/ngày) hoặc báo mất tài liệu. Độc giả cần hoàn tất khoản phạt trước khi mượn sách mới.
          </p>
        </div>
      </header>

      <div className="tab-strip">
        {FINE_TABS.map((t) => (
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
        <TableSkeleton rows={5} columns={isStaff ? 8 : 7} />
      ) : fines.length === 0 ? (
        <EmptyState
          icon={Receipt}
          title="Không có khoản phạt nào"
          description="Mọi tài liệu được trả đúng hạn sẽ không phát sinh phí phạt."
        />
      ) : (
        <div className="data-table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Mã</th>
                {isStaff && <th>Độc giả</th>}
                <th>Sách / Phiếu</th>
                <th>Lý do</th>
                <th>Số tiền</th>
                <th>Trạng thái</th>
                <th>Xử lý lúc</th>
                {isStaff && <th>Thao tác</th>}
              </tr>
            </thead>
            <tbody>
              {fines.map((fine) => (
                <tr key={fine.id}>
                  <td className="mono">#{fine.id}</td>
                  {isStaff && (
                    <td>
                      <strong>{fine.fullName || fine.username}</strong>
                      <div className="text-muted mono" style={{ fontSize: '0.78rem' }}>
                        @{fine.username}
                      </div>
                    </td>
                  )}
                  <td>
                    <strong>{fine.bookTitle || '—'}</strong>
                    <div className="text-muted mono" style={{ fontSize: '0.76rem' }}>
                      Phiếu #{fine.borrowRecordId}
                    </div>
                  </td>
                  <td>{fine.reason}</td>
                  <td className="mono" style={{ fontWeight: 700 }}>
                    {formatCurrencyVND(fine.amount)}
                  </td>
                  <td>
                    <StatusBadge status={fine.status} />
                  </td>
                  <td className="mono">
                    {fine.paidAt ? formatDateTime(fine.paidAt) : '—'}
                    {fine.processedBy && (
                      <div className="text-muted" style={{ fontSize: '0.75rem' }}>
                        bởi {fine.processedBy}
                      </div>
                    )}
                  </td>
                  {isStaff && (
                    <td>
                      {fine.status === 'UNPAID' && fine.username !== username && (
                        <div className="data-table__actions">
                          <Button
                            size="sm"
                            variant="primary"
                            onClick={() =>
                              handleAction(() => fineApi.pay(fine.id), `Đã xác nhận thu phạt #${fine.id}.`)
                            }
                          >
                            Thu tiền
                          </Button>
                          {isAdmin && (
                            <Button
                              size="sm"
                              variant="secondary"
                              onClick={() =>
                                handleAction(() => fineApi.waive(fine.id), `Đã miễn giảm khoản phạt #${fine.id}.`)
                              }
                            >
                              Miễn giảm
                            </Button>
                          )}
                        </div>
                      )}
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

export default FinesPage;
