import { Link } from 'react-router-dom';
import Button from '../../components/common/Button/Button';

function NotFoundPage() {
  return (
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 24 }}>
      <div className="surface-panel" style={{ padding: 32, maxWidth: 460, textAlign: 'center' }}>
        <p className="mono text-muted" style={{ fontSize: '0.85rem' }}>404 · NOT FOUND</p>
        <h1 style={{ marginTop: 8, fontSize: '1.5rem' }}>Không tìm thấy trang</h1>
        <p className="text-secondary" style={{ marginTop: 8, marginBottom: 20 }}>
          Đường dẫn bạn truy cập không tồn tại hoặc đã được di chuyển.
        </p>
        <Link to="/">
          <Button variant="primary">Quay về Tổng quan</Button>
        </Link>
      </div>
    </div>
  );
}

export default NotFoundPage;
