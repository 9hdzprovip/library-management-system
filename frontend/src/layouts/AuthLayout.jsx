import { Library } from 'lucide-react';
import { Outlet } from 'react-router-dom';
import './AuthLayout.css';

function AuthLayout() {
  return (
    <div className="auth-shell">
      <aside className="auth-shell__aside">
        <div className="auth-shell__brand">
          <div className="auth-shell__mark">
            <Library size={22} />
          </div>
          <div>
            <strong>Thư Viện Bách Khoa</strong>
            <span>Circulation &amp; Catalog Platform</span>
          </div>
        </div>

        <div className="auth-shell__manifesto">
          <h1>Hệ thống lưu thông học liệu &amp; kiểm soát tồn kho thời gian thực.</h1>
          <p>
            Tra cứu tài liệu đa điều kiện, gửi yêu cầu mượn trực tuyến, theo dõi hàng đợi giữ chỗ
            FIFO, gia hạn phiếu mượn và quản lý khoản phạt minh bạch.
          </p>
        </div>

        <dl className="auth-shell__specs">
          <div>
            <dt>Hạn mức mượn</dt>
            <dd className="mono">5 cuốn / độc giả</dd>
          </div>
          <div>
            <dt>Thời hạn mặc định</dt>
            <dd className="mono">14 ngày · Gia hạn 2x</dd>
          </div>
          <div>
            <dt>Giữ chỗ tự động</dt>
            <dd className="mono">Hàng đợi FIFO 48h</dd>
          </div>
        </dl>
      </aside>

      <main className="auth-shell__main">
        <div className="auth-shell__card">
          <Outlet />
        </div>
      </main>
    </div>
  );
}

export default AuthLayout;
