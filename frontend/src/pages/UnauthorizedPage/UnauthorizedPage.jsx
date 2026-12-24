import { Link } from 'react-router-dom';
import Button from '../../components/common/Button/Button';

function UnauthorizedPage() {
  return (
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 24 }}>
      <div className="surface-panel" style={{ padding: 32, maxWidth: 460, textAlign: 'center' }}>
        <p className="mono text-muted" style={{ fontSize: '0.85rem' }}>403 · FORBIDDEN</p>
        <h1 style={{ marginTop: 8, fontSize: '1.5rem' }}>Không đủ quyền truy cập</h1>
        <p className="text-secondary" style={{ marginTop: 8, marginBottom: 20 }}>
          Chức năng này chỉ dành cho Thủ thư hoặc Quản trị viên hệ thống.
        </p>
        <Link to="/">
          <Button variant="primary">Quay về Tổng quan</Button>
        </Link>
      </div>
    </div>
  );
}

export default UnauthorizedPage;
