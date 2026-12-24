import { useEffect, useState } from 'react';
import { ShieldCheck } from 'lucide-react';
import auditLogApi from '../../../api/auditLogApi';
import { EmptyState, TableSkeleton } from '../../../components/common/Feedback/Feedback';
import { formatDateTime } from '../../../utils/formatDate';

function AuditLogPage() {
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    auditLogApi
      .getRecent()
      .then((data) => setLogs(Array.isArray(data) ? data : []))
      .catch((err) => setError(err?.message || 'Không thể tải nhật ký kiểm toán.'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <section className="page-shell">
      <header className="page-header">
        <div>
          <h1 className="page-header__title">Nhật ký Kiểm toán Hệ thống</h1>
          <p className="page-header__subtitle">
            Theo dõi 100 thao tác nghiệp vụ quan trọng gần nhất (duyệt mượn, trả sách, báo mất, thu phạt, sửa kho).
          </p>
        </div>
      </header>

      {error && <div className="alert-banner alert-banner--error">{error}</div>}

      {loading ? (
        <TableSkeleton rows={6} columns={5} />
      ) : logs.length === 0 ? (
        <EmptyState
          icon={ShieldCheck}
          title="Chưa có nhật ký nào"
          description="Mọi thao tác duyệt phiếu, trả sách, xử lý phạt hoặc thay đổi tồn kho sẽ được ghi nhận tại đây."
        />
      ) : (
        <div className="data-table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Thời gian</th>
                <th>Người thực hiện</th>
                <th>Hành động</th>
                <th>Đối tượng</th>
                <th>Chi tiết</th>
              </tr>
            </thead>
            <tbody>
              {logs.map((item) => (
                <tr key={item.id}>
                  <td className="mono">{formatDateTime(item.createdAt)}</td>
                  <td className="mono">@{item.actorUsername}</td>
                  <td>
                    <span className="book-item__cat mono">{item.action}</span>
                  </td>
                  <td className="mono">
                    {item.entityType} #{item.entityId}
                  </td>
                  <td className="text-secondary">{item.details}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

export default AuditLogPage;
