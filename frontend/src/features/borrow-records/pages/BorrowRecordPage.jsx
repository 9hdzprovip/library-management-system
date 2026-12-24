import { useCallback, useEffect, useState } from 'react';
import { Bell, Check, Clock, Plus, RefreshCw, Repeat, RotateCcw, XCircle } from 'lucide-react';
import bookApi from '../../../api/bookApi';
import borrowRecordApi from '../../../api/borrowRecordApi';
import notificationApi from '../../../api/notificationApi';
import userApi from '../../../api/userApi';
import Button from '../../../components/common/Button/Button';
import { EmptyState, TableSkeleton } from '../../../components/common/Feedback/Feedback';
import Modal from '../../../components/common/Modal/Modal';
import Pagination from '../../../components/common/Pagination/Pagination';
import StatusBadge from '../../../components/common/StatusBadge/StatusBadge';
import { formatDate } from '../../../utils/formatDate';
import { getSession, isAdminRole, isStaffRole } from '../../../utils/session';
import BorrowForm from '../components/BorrowForm';

const STATUS_TABS = [
  { key: '', label: 'Tất cả' },
  { key: 'PENDING', label: 'Chờ duyệt' },
  { key: 'BORROWED', label: 'Đang mượn' },
  { key: 'OVERDUE', label: 'Quá hạn' },
  { key: 'RETURNED', label: 'Đã trả' },
  { key: 'LOST', label: 'Báo mất' },
];

function BorrowRecordPage() {
  const { role } = getSession();
  const isStaff = isStaffRole(role);
  const isAdmin = isAdminRole(role);

  const [recordsPage, setRecordsPage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [statusFilter, setStatusFilter] = useState('');
  const [keyword, setKeyword] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const [isCounterModalOpen, setIsCounterModalOpen] = useState(false);
  const [users, setUsers] = useState([]);
  const [books, setBooks] = useState([]);
  const [saving, setSaving] = useState(false);

  const loadRecords = useCallback(async () => {
    try {
      setLoading(true);
      setError('');
      const params = { page, size: 12 };
      if (statusFilter) params.status = statusFilter;
      if (keyword.trim()) params.keyword = keyword.trim();

      const data = isStaff
        ? await borrowRecordApi.getPaged(params)
        : await borrowRecordApi.getMyPaged(params);
      setRecordsPage(data);
    } catch (err) {
      setError(err?.message || 'Không thể tải danh sách phiếu mượn.');
    } finally {
      setLoading(false);
    }
  }, [isStaff, page, statusFilter, keyword]);

  useEffect(() => {
    const timer = setTimeout(() => {
      loadRecords();
    }, 180);
    return () => clearTimeout(timer);
  }, [loadRecords]);

  async function openCounterCheckout() {
    setError('');
    try {
      const [bookList, userList] = await Promise.all([
        bookApi.getAll(),
        isAdmin ? userApi.getAll() : Promise.resolve([]),
      ]);
      setBooks(Array.isArray(bookList) ? bookList : []);
      setUsers(Array.isArray(userList) ? userList : []);
      setIsCounterModalOpen(true);
    } catch (err) {
      setError(err?.message || 'Không thể tải danh sách sách/độc giả.');
    }
  }

  async function runAction(fn, successMsg) {
    try {
      setError('');
      await fn();
      setFeedback(successMsg);
      window.dispatchEvent(new Event('notifications_updated'));
      await loadRecords();
    } catch (err) {
      setError(err?.message || 'Thao tác thất bại.');
    }
  }

  async function handleCounterSave(payload) {
    try {
      setSaving(true);
      setError('');
      await borrowRecordApi.borrowBook(payload);
      setFeedback('Đã tạo phiếu mượn tại quầy thành công.');
      setIsCounterModalOpen(false);
      await loadRecords();
    } catch (err) {
      setError(err?.message || 'Không thể tạo phiếu mượn.');
    } finally {
      setSaving(false);
    }
  }

  const records = recordsPage.content || [];

  return (
    <section className="page-shell">
      <header className="page-header">
        <div>
          <h1 className="page-header__title">
            {isStaff ? 'Quản lý Lưu thông Mượn — Trả' : 'Lịch sử & Phiếu mượn của tôi'}
          </h1>
          <p className="page-header__subtitle">
            {isStaff
              ? 'Duyệt yêu cầu mượn trực tuyến, xác nhận trả sách, gia hạn và xử lý quá hạn/mất sách.'
              : 'Theo dõi trạng thái yêu cầu mượn, hạn trả và gia hạn trực tuyến (tối đa 2 lần).'}
          </p>
        </div>

        {isStaff && (
          <div className="page-header__actions">
            <Button
              variant="secondary"
              onClick={() =>
                runAction(
                  async () => {
                    const updated = await borrowRecordApi.updateOverdue();
                    return updated;
                  },
                  'Đã hoàn tất quét và cập nhật các phiếu quá hạn.',
                )
              }
            >
              <Clock size={15} />
              <span>Quét quá hạn</span>
            </Button>
            {isAdmin && (
              <Button variant="primary" onClick={openCounterCheckout}>
                <Plus size={16} />
                <span>Tạo phiếu tại quầy</span>
              </Button>
            )}
          </div>
        )}
      </header>

      <div className="tab-strip" role="tablist" aria-label="Lọc trạng thái phiếu mượn">
        {STATUS_TABS.map((tab) => (
          <button
            key={tab.key || 'ALL'}
            type="button"
            role="tab"
            aria-selected={statusFilter === tab.key}
            className={`tab-strip__btn ${statusFilter === tab.key ? 'tab-strip__btn--active' : ''}`}
            onClick={() => {
              setStatusFilter(tab.key);
              setPage(0);
            }}
          >
            {tab.label}
          </button>
        ))}
      </div>

      <div className="filter-bar">
        <div className="filter-bar__field filter-bar__field--grow">
          <label className="filter-bar__label" htmlFor="borrow-keyword">
            Tìm theo tên sách, ISBN hoặc tên độc giả
          </label>
          <input
            id="borrow-keyword"
            className="control-input"
            placeholder="Nhập từ khóa tìm kiếm..."
            value={keyword}
            onChange={(e) => {
              setKeyword(e.target.value);
              setPage(0);
            }}
          />
        </div>
      </div>

      {feedback && (
        <div className="alert-banner alert-banner--success">
          <span>{feedback}</span>
          <Button size="sm" variant="ghost" onClick={() => setFeedback('')}>
            Đóng
          </Button>
        </div>
      )}
      {error && <div className="alert-banner alert-banner--error">{error}</div>}

      {loading ? (
        <TableSkeleton rows={6} columns={isStaff ? 7 : 6} />
      ) : records.length === 0 ? (
        <EmptyState
          icon={Repeat}
          title="Chưa có phiếu mượn nào"
          description={
            isStaff
              ? 'Không có phiếu mượn khớp bộ lọc hiện tại.'
              : 'Bạn có thể vào Danh mục sách để gửi yêu cầu mượn tài liệu.'
          }
        />
      ) : (
        <div className="data-table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Mã</th>
                {isStaff && <th>Độc giả</th>}
                <th>Tài liệu</th>
                <th>Ngày mượn</th>
                <th>Hạn trả</th>
                <th>Gia hạn</th>
                <th>Trạng thái</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {records.map((rec) => (
                <tr key={rec.id}>
                  <td className="mono">#{rec.id}</td>
                  {isStaff && (
                    <td>
                      <strong>{rec.fullName || rec.username}</strong>
                      <div className="text-muted mono" style={{ fontSize: '0.78rem' }}>
                        @{rec.username}
                      </div>
                    </td>
                  )}
                  <td>
                    <strong>{rec.bookTitle}</strong>
                    {rec.bookIsbn && (
                      <div className="text-muted mono" style={{ fontSize: '0.76rem' }}>
                        ISBN {rec.bookIsbn}
                      </div>
                    )}
                  </td>
                  <td className="mono">{formatDate(rec.borrowDate)}</td>
                  <td className="mono">
                    {formatDate(rec.dueDate)}
                    {rec.returnDate && (
                      <div className="text-muted" style={{ fontSize: '0.75rem' }}>
                        Trả: {formatDate(rec.returnDate)}
                      </div>
                    )}
                  </td>
                  <td className="mono">{rec.renewalCount ?? 0} / 2</td>
                  <td>
                    <StatusBadge status={rec.status} />
                  </td>
                  <td>
                    <div className="data-table__actions">
                      {isStaff && rec.status === 'PENDING' && (
                        <>
                          <Button
                            size="sm"
                            variant="primary"
                            onClick={() =>
                              runAction(() => borrowRecordApi.approve(rec.id), `Đã duyệt phiếu #${rec.id}.`)
                            }
                          >
                            <Check size={14} />
                            <span>Duyệt</span>
                          </Button>
                          <Button
                            size="sm"
                            variant="danger"
                            onClick={() =>
                              runAction(
                                () => borrowRecordApi.reject(rec.id, { notes: 'Thủ thư từ chối yêu cầu' }),
                                `Đã từ chối phiếu #${rec.id}.`,
                              )
                            }
                          >
                            <XCircle size={14} />
                            <span>Từ chối</span>
                          </Button>
                        </>
                      )}

                      {!isStaff && rec.status === 'PENDING' && (
                        <Button
                          size="sm"
                          variant="secondary"
                          onClick={() =>
                            runAction(() => borrowRecordApi.cancel(rec.id), `Đã hủy yêu cầu #${rec.id}.`)
                          }
                        >
                          Hủy yêu cầu
                        </Button>
                      )}

                      {rec.status === 'BORROWED' && (
                        <Button
                          size="sm"
                          variant="secondary"
                          onClick={() =>
                            runAction(() => borrowRecordApi.renew(rec.id), `Đã gia hạn phiếu #${rec.id}.`)
                          }
                        >
                          <RefreshCw size={13} />
                          <span>Gia hạn</span>
                        </Button>
                      )}

                      {isStaff && (rec.status === 'BORROWED' || rec.status === 'OVERDUE') && (
                        <>
                          <Button
                            size="sm"
                            variant="primary"
                            onClick={() =>
                              runAction(
                                () => borrowRecordApi.returnBook(rec.id),
                                `Đã xác nhận trả sách phiếu #${rec.id}.`,
                              )
                            }
                          >
                            <RotateCcw size={13} />
                            <span>Trả sách</span>
                          </Button>
                          <Button
                            size="sm"
                            variant="danger"
                            onClick={() => {
                              if (window.confirm(`Xác nhận báo mất sách cho phiếu #${rec.id}?`)) {
                                runAction(
                                  () => borrowRecordApi.markLost(rec.id, { notes: 'Độc giả báo mất sách' }),
                                  `Đã ghi nhận báo mất phiếu #${rec.id} và tạo khoản phạt.`,
                                );
                              }
                            }}
                          >
                            Báo mất
                          </Button>
                        </>
                      )}

                      {isStaff && rec.status === 'OVERDUE' && (
                        <Button
                          size="sm"
                          variant="brass"
                          onClick={() =>
                            runAction(
                              () =>
                                notificationApi.create({
                                  userId: rec.userId,
                                  type: 'OVERDUE',
                                  referenceId: rec.id,
                                  title: 'Nhắc nhở sách quá hạn',
                                  message: `Phiếu mượn #${rec.id} (${rec.bookTitle}) đã quá hạn từ ngày ${formatDate(rec.dueDate)}. Vui lòng mang sách đến thư viện hoàn trả.`,
                                }),
                              `Đã gửi thông báo nhắc hạn tới @${rec.username}.`,
                            )
                          }
                        >
                          <Bell size={13} />
                          <span>Nhắc hạn</span>
                        </Button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Pagination
        page={recordsPage.page}
        totalPages={recordsPage.totalPages}
        totalElements={recordsPage.totalElements}
        onPageChange={setPage}
      />

      <Modal
        isOpen={isCounterModalOpen}
        title="Tạo phiếu mượn trực tiếp tại quầy"
        onClose={() => setIsCounterModalOpen(false)}
      >
        {users.length === 0 ? (
          <p className="text-secondary">
            Chức năng chọn độc giả trực tiếp cần quyền ADMIN, hoặc độc giả có thể tự gửi yêu cầu từ Danh mục sách để Thủ thư duyệt.
          </p>
        ) : (
          <BorrowForm
            users={users}
            books={books}
            saving={saving}
            onCancel={() => setIsCounterModalOpen(false)}
            onSave={handleCounterSave}
          />
        )}
      </Modal>
    </section>
  );
}

export default BorrowRecordPage;
