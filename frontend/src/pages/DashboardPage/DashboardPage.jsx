import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertTriangle,
  BookOpen,
  BookmarkCheck,
  Clock,
  Receipt,
  Repeat,
  Users,
} from 'lucide-react';
import borrowRecordApi from '../../api/borrowRecordApi';
import dashboardApi from '../../api/dashboardApi';
import fineApi from '../../api/fineApi';
import reservationApi from '../../api/reservationApi';
import Button from '../../components/common/Button/Button';
import { TableSkeleton } from '../../components/common/Feedback/Feedback';
import StatusBadge from '../../components/common/StatusBadge/StatusBadge';
import { formatCurrencyVND, formatDate } from '../../utils/formatDate';
import { getSession, isAdminRole, isStaffRole } from '../../utils/session';
import './DashboardPage.css';

function MetricTile({ label, value, hint, icon: Icon, alert = false }) {
  return (
    <div className={`metric-tile ${alert ? 'metric-tile--alert' : ''}`}>
      <div className="metric-tile__head">
        <span>{label}</span>
        {Icon && <Icon size={16} />}
      </div>
      <div className="metric-tile__value mono">{value}</div>
      {hint && <div className="metric-tile__hint">{hint}</div>}
    </div>
  );
}

function DashboardPage() {
  const { role, fullName, username } = getSession();
  const isStaff = isStaffRole(role);
  const isAdmin = isAdminRole(role);

  const [summary, setSummary] = useState(null);
  const [readerStats, setReaderStats] = useState({
    activeBorrows: 0,
    overdueBorrows: 0,
    waitingReservations: 0,
    unpaidFines: 0,
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;

    async function load() {
      try {
        setLoading(true);
        setError('');
        const sumData = await dashboardApi.getSummary();
        if (!active) return;
        setSummary(sumData);

        if (!isStaff) {
          const [myBorrows, myRes, myFines] = await Promise.all([
            borrowRecordApi.getMyRecords(),
            reservationApi.getMy(),
            fineApi.getMy(),
          ]);
          if (!active) return;
          const borrows = Array.isArray(myBorrows) ? myBorrows : [];
          const resList = Array.isArray(myRes) ? myRes : [];
          const fines = Array.isArray(myFines) ? myFines : [];
          setReaderStats({
            activeBorrows: borrows.filter((b) => b.status === 'BORROWED' || b.status === 'PENDING').length,
            overdueBorrows: borrows.filter((b) => b.status === 'OVERDUE').length,
            waitingReservations: resList.filter(
              (r) => r.status === 'WAITING' || r.status === 'READY_FOR_PICKUP',
            ).length,
            unpaidFines: fines
              .filter((f) => f.status === 'UNPAID')
              .reduce((acc, f) => acc + Number(f.amount || 0), 0),
          });
        }
      } catch (err) {
        if (active) {
          setError(err?.message || 'Không thể tải dữ liệu tổng quan.');
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    load();
    return () => {
      active = false;
    };
  }, [isStaff]);

  const maxBorrowCount = Math.max(
    1,
    ...(summary?.topBorrowedBooks || []).map((b) => Number(b.borrowCount || 0)),
  );

  return (
    <section className="page-shell">
      <header className="page-header">
        <div>
          <h1 className="page-header__title">Xin chào, {fullName || username}</h1>
          <p className="page-header__subtitle">
            {isStaff
              ? 'Tổng hợp trạng thái kho tài liệu, phiếu chờ duyệt, quá hạn và doanh thu phạt.'
              : 'Theo dõi tình trạng tài liệu cá nhân, hàng đợi giữ chỗ và khám phá giáo trình Bách Khoa.'}
          </p>
        </div>

        <div className="page-header__actions">
          <Link to="/books">
            <Button variant="primary">Tra cứu danh mục sách</Button>
          </Link>
          <Link to="/borrow-records">
            <Button variant="secondary">
              {isStaff ? 'Duyệt phiếu mượn' : 'Phiếu mượn của tôi'}
            </Button>
          </Link>
        </div>
      </header>

      {error && <div className="alert-banner alert-banner--error">{error}</div>}

      {loading ? (
        <TableSkeleton rows={4} columns={4} />
      ) : summary ? (
        <>
          <div className="dashboard-metrics">
            <MetricTile
              label="Đầu sách trong kho"
              value={summary.totalBooks}
              hint={`${summary.availablePhysicalCopies} / ${summary.totalPhysicalCopies} bản sẵn sàng`}
              icon={BookOpen}
            />
            {isStaff ? (
              <>
                <MetricTile
                  label="Yêu cầu chờ duyệt"
                  value={summary.pendingBorrows}
                  hint="Phiếu PENDING cần xử lý"
                  icon={Clock}
                />
                <MetricTile
                  label="Đang cho mượn"
                  value={summary.activeBorrows}
                  hint={`Giữ chỗ hoạt động: ${summary.activeReservations}`}
                  icon={Repeat}
                />
                <MetricTile
                  label="Phiếu quá hạn"
                  value={summary.overdueBorrows}
                  hint={`Tổng độc giả & NV: ${summary.totalUsers}`}
                  icon={AlertTriangle}
                  alert={summary.overdueBorrows > 0}
                />
                <MetricTile
                  label="Phạt chưa thu"
                  value={formatCurrencyVND(summary.unpaidFinesTotal)}
                  hint="Tích lũy từ phiếu trễ/mất"
                  icon={Receipt}
                  alert={Number(summary.unpaidFinesTotal || 0) > 0}
                />
                {isAdmin ? (
                  <MetricTile
                    label="Tài khoản hệ thống"
                    value={summary.totalUsers}
                    hint={`${summary.totalAuthors} tác giả · ${summary.totalCategories} thể loại`}
                    icon={Users}
                  />
                ) : (
                  <MetricTile
                    label="Danh mục biên mục"
                    value={`${summary.totalAuthors} / ${summary.totalCategories}`}
                    hint="Tác giả · Thể loại trong hệ thống"
                    icon={Users}
                  />
                )}
              </>
            ) : (
              <>
                <MetricTile
                  label="Đang mượn / Chờ duyệt"
                  value={`${readerStats.activeBorrows} / 5`}
                  hint="Hạn mức tối đa 5 cuốn"
                  icon={Repeat}
                />
                <MetricTile
                  label="Giữ chỗ hàng đợi"
                  value={readerStats.waitingReservations}
                  hint="Lượt đặt giữ chỗ hoạt động"
                  icon={BookmarkCheck}
                />
                <MetricTile
                  label="Sách quá hạn"
                  value={readerStats.overdueBorrows}
                  hint={`Phạt chưa đóng: ${formatCurrencyVND(readerStats.unpaidFines)}`}
                  icon={AlertTriangle}
                  alert={readerStats.overdueBorrows > 0 || readerStats.unpaidFines > 0}
                />
              </>
            )}
          </div>

          <div className="dashboard-panels">
            <section className="panel-box">
              <div className="panel-box__head">
                <h2>Tài liệu được mượn nhiều nhất</h2>
                <Link to="/books" style={{ fontSize: '0.85rem', color: 'var(--accent-primary)', fontWeight: 600 }}>
                  Xem kho sách
                </Link>
              </div>
              {summary.topBorrowedBooks?.length > 0 ? (
                <ul className="top-books-list">
                  {summary.topBorrowedBooks.map((item) => {
                    const pct = Math.round((Number(item.borrowCount || 0) / maxBorrowCount) * 100);
                    return (
                      <li key={item.bookId} className="top-book-row">
                        <div className="top-book-row__labels">
                          <span className="truncate" style={{ fontWeight: 600 }}>
                            {item.title}
                          </span>
                          <span className="mono text-secondary">{item.borrowCount} lượt</span>
                        </div>
                        <div className="top-book-row__bar">
                          <div className="top-book-row__fill" style={{ width: `${pct}%` }} />
                        </div>
                      </li>
                    );
                  })}
                </ul>
              ) : (
                <p className="text-muted">Chưa có dữ liệu thống kê lượt mượn.</p>
              )}
            </section>

            {isStaff && (
              <section className="panel-box">
                <div className="panel-box__head">
                  <h2>Hoạt động lưu thông gần đây</h2>
                  <Link
                    to="/borrow-records"
                    style={{ fontSize: '0.85rem', color: 'var(--accent-primary)', fontWeight: 600 }}
                  >
                    Tất cả phiếu
                  </Link>
                </div>
                {summary.recentBorrows?.length > 0 ? (
                  <div className="data-table-wrap">
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>Độc giả</th>
                          <th>Tài liệu</th>
                          <th>Hạn trả</th>
                          <th>Trạng thái</th>
                        </tr>
                      </thead>
                      <tbody>
                        {summary.recentBorrows.map((rec) => (
                          <tr key={rec.id}>
                            <td>
                              <strong>{rec.fullName || rec.username}</strong>
                            </td>
                            <td className="truncate" style={{ maxWidth: 200 }}>
                              {rec.bookTitle}
                            </td>
                            <td className="mono">{formatDate(rec.dueDate)}</td>
                            <td>
                              <StatusBadge status={rec.status} />
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                ) : (
                  <p className="text-muted">Chưa có giao dịch mượn trả gần đây.</p>
                )}
              </section>
            )}
          </div>
        </>
      ) : null}
    </section>
  );
}

export default DashboardPage;
