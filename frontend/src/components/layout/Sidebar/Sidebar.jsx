import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard,
  BookOpen,
  Repeat,
  BookmarkCheck,
  Receipt,
  PenTool,
  Tags,
  Users,
  ShieldCheck,
  X,
} from 'lucide-react';
import hustCrest from '../../../assets/images/hust-crest.png';
import { getSession, isAdminRole, isStaffRole } from '../../../utils/session';
import './Sidebar.css';

function Sidebar({ mobileOpen, onClose }) {
  const { role } = getSession();
  const isStaff = isStaffRole(role);
  const isAdmin = isAdminRole(role);

  const navGroups = [
    {
      label: 'Lưu thông & Tra cứu',
      items: [
        { to: '/', label: 'Tổng quan', icon: LayoutDashboard, end: true },
        { to: '/books', label: 'Danh mục sách', icon: BookOpen },
        { to: '/borrow-records', label: isStaff ? 'Quản lý mượn trả' : 'Phiếu mượn của tôi', icon: Repeat },
        { to: '/reservations', label: isStaff ? 'Hàng đợi giữ chỗ' : 'Đặt giữ chỗ', icon: BookmarkCheck },
        { to: '/fines', label: isStaff ? 'Quản lý tiền phạt' : 'Khoản phạt của tôi', icon: Receipt },
      ],
    },
    ...(isStaff
      ? [
          {
            label: 'Biên mục tài liệu',
            items: [
              { to: '/authors', label: 'Tác giả', icon: PenTool },
              { to: '/categories', label: 'Thể loại', icon: Tags },
            ],
          },
        ]
      : []),
    ...(isAdmin
      ? [
          {
            label: 'Hệ thống',
            items: [
              { to: '/users', label: 'Tài khoản & Phân quyền', icon: Users },
              { to: '/audit-logs', label: 'Nhật ký kiểm toán', icon: ShieldCheck },
            ],
          },
        ]
      : []),
  ];

  return (
    <>
      {mobileOpen && <div className="sidebar-backdrop" onClick={onClose} aria-hidden="true" />}
      <aside className={`sidebar ${mobileOpen ? 'sidebar--open' : ''}`} aria-label="Điều hướng chính">
        <div className="sidebar__brand">
          <div className="sidebar__crest-frame">
            <img src={hustCrest} alt="Logo Đại học Bách Khoa Hà Nội" className="sidebar__crest" />
          </div>
          <div className="sidebar__brand-text">
            <strong>Thư viện Tạ Quang Bửu</strong>
            <span>Đại học Bách Khoa Hà Nội</span>
          </div>
          <button
            type="button"
            className="sidebar__close-mobile"
            onClick={onClose}
            aria-label="Đóng thanh điều hướng"
          >
            <X size={18} />
          </button>
        </div>

        <nav className="sidebar__nav">
          {navGroups.map((group) => (
            <div key={group.label} className="sidebar__group">
              <div className="sidebar__group-label">{group.label}</div>
              <ul className="sidebar__list">
                {group.items.map((item) => {
                  const Icon = item.icon;
                  return (
                    <li key={item.to}>
                      <NavLink
                        to={item.to}
                        end={item.end}
                        onClick={onClose}
                        className={({ isActive }) =>
                          `sidebar__link ${isActive ? 'sidebar__link--active' : ''}`
                        }
                      >
                        <Icon size={17} />
                        <span>{item.label}</span>
                      </NavLink>
                    </li>
                  );
                })}
              </ul>
            </div>
          ))}
        </nav>

        <div className="sidebar__footer">
          <span className="mono">HUST Library · TQB Portal</span>
        </div>
      </aside>
    </>
  );
}

export default Sidebar;
