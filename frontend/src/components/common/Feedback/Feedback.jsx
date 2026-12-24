import './Skeleton.css';

export function TableSkeleton({ rows = 5, columns = 5 }) {
  return (
    <div className="data-table-wrap" aria-busy="true" aria-label="Đang tải dữ liệu">
      <table className="data-table">
        <thead>
          <tr>
            {Array.from({ length: columns }).map((_, idx) => (
              <th key={idx}>
                <span className="skeleton-line skeleton-line--th" />
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {Array.from({ length: rows }).map((_, rIdx) => (
            <tr key={rIdx}>
              {Array.from({ length: columns }).map((__, cIdx) => (
                <td key={cIdx}>
                  <span className="skeleton-line" />
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export function EmptyState({ icon: Icon, title, description, action }) {
  return (
    <div className="empty-state surface-panel">
      {Icon && (
        <div className="empty-state__icon">
          <Icon size={22} />
        </div>
      )}
      <h3 className="empty-state__title">{title}</h3>
      {description && <p className="empty-state__desc">{description}</p>}
      {action && <div className="empty-state__action">{action}</div>}
    </div>
  );
}
