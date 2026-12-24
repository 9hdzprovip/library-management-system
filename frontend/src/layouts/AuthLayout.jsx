import { Outlet } from 'react-router-dom';
import hustCrest from '../assets/images/hust-crest.png';
import './AuthLayout.css';

const COVER_COLUMNS = [
  [
    '/covers/hust-ai-hien-dai.png',
    '/covers/hust-vldc-co-hoc.webp',
    '/covers/hust-do-thi.jpg',
    '/covers/clean-code.jpg',
  ],
  [
    '/covers/hust-dieu-khien.jpg',
    '/covers/ddia.jpg',
    '/covers/hust-xstk.webp',
    '/covers/hust-kt-hoa-hoc.jpg',
  ],
  [
    '/covers/hust-thiet-ke-cn.webp',
    '/covers/eff-java.jpg',
    '/covers/hust-vldc-nhiet.webp',
    '/covers/hust-phuong-phap-tinh.jpg',
  ],
];

function AuthLayout() {
  return (
    <div className="auth-shell">
      <aside className="auth-shell__aside">
        <div className="auth-shell__mosaic" aria-hidden="true">
          {COVER_COLUMNS.map((column, colIdx) => (
            <div key={colIdx} className={`auth-shell__col auth-shell__col--${colIdx}`}>
              {column.map((src) => (
                <div key={src} className="auth-shell__cover-slot">
                  <img src={src} alt="" loading="eager" />
                </div>
              ))}
            </div>
          ))}
        </div>

        <div className="auth-shell__scrim" aria-hidden="true" />

        <div className="auth-shell__brand">
          <div className="auth-shell__crest-frame">
            <img src={hustCrest} alt="Logo Đại học Bách Khoa Hà Nội" className="auth-shell__crest" />
          </div>
          <div>
            <strong>Thư viện Tạ Quang Bửu</strong>
            <span>Đại học Bách Khoa Hà Nội</span>
          </div>
        </div>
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
