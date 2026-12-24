import { Outlet } from 'react-router-dom';
import hustCrest from '../assets/images/hust-crest.png';
import './AuthLayout.css';

function AuthLayout() {
  return (
    <div className="auth-shell">
      <aside className="auth-shell__aside">
        <div className="auth-shell__brand">
          <div className="auth-shell__crest-frame">
            <img src={hustCrest} alt="Logo Đại học Bách Khoa Hà Nội" className="auth-shell__crest" />
          </div>
          <div>
            <strong>Thư viện Tạ Quang Bửu</strong>
            <span>Đại học Bách Khoa Hà Nội</span>
          </div>
        </div>

        <div className="auth-shell__manifesto">
          <h1>Cổng tra cứu học liệu &amp; lưu thông trực tuyến.</h1>
          <p>
            Tìm kiếm giáo trình theo tên sách, mã ISBN, tác giả hoặc chuyên ngành; gửi yêu cầu mượn,
            gia hạn phiếu và đặt giữ chỗ tự động cho bạn đọc Bách Khoa.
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
