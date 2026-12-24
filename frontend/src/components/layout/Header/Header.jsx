import { useCallback, useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, CheckCheck, LogOut, Menu } from 'lucide-react';
import authApi from '../../../api/authApi';
import notificationApi from '../../../api/notificationApi';
import { clearSession, getSession } from '../../../utils/session';
import { formatRelativeTime } from '../../../utils/formatDate';
import StatusBadge from '../../common/StatusBadge/StatusBadge';
import './Header.css';

function resolveRouteForNotification(type) {
  switch (type) {
    case 'RESERVATION_READY':
      return '/reservations';
    case 'FINE_ISSUED':
      return '/fines';
    case 'BORROW_REQUESTED':
    case 'BORROW_APPROVED':
    case 'BORROW_REJECTED':
    case 'DUE_SOON':
    case 'OVERDUE':
    case 'BOOK_RETURNED':
      return '/borrow-records';
    default:
      return '/borrow-records';
  }
}

function Header({ onToggleSidebar }) {
  const navigate = useNavigate();
  const { username, fullName, role, refreshToken } = getSession();
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const dropdownRef = useRef(null);

  const loadNotifications = useCallback(async () => {
    try {
      const [list, countRes] = await Promise.all([
        notificationApi.getMyNotifications(),
        notificationApi.getUnreadCount(),
      ]);
      setNotifications(Array.isArray(list) ? list : []);
      setUnreadCount(Number(countRes?.unreadCount || 0));
    } catch {
      // Silent fail on background header fetch; session refresh handled by axiosClient
    }
  }, []);

  useEffect(() => {
    let active = true;
    const syncNotifications = async () => {
      if (active) {
        await loadNotifications();
      }
    };
    const timer = setTimeout(syncNotifications, 0);

    const onRefreshEvent = () => loadNotifications();
    window.addEventListener('notifications_updated', onRefreshEvent);

    const onOutsideClick = (event) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
        setIsDropdownOpen(false);
      }
    };
    document.addEventListener('mousedown', onOutsideClick);

    return () => {
      active = false;
      clearTimeout(timer);
      window.removeEventListener('notifications_updated', onRefreshEvent);
      document.removeEventListener('mousedown', onOutsideClick);
    };
  }, [loadNotifications]);

  async function handleMarkAllRead() {
    try {
      await notificationApi.markAllAsRead();
      await loadNotifications();
    } catch {
      // Ignore transient error
    }
  }

  async function handleNotificationClick(item) {
    if (!item.read) {
      try {
        await notificationApi.markAsRead(item.id);
        await loadNotifications();
      } catch {
        // Ignore
      }
    }
    setIsDropdownOpen(false);
    navigate(resolveRouteForNotification(item.type));
  }

  async function handleLogout() {
    try {
      if (refreshToken) {
        await authApi.logout(refreshToken);
      }
    } catch {
      // Always clear local session on logout
    } finally {
      clearSession();
      navigate('/login', { replace: true });
    }
  }

  const avatarInitial = (fullName || username || 'U').charAt(0).toUpperCase();

  return (
    <header className="topbar">
      <div className="topbar__left">
        <button
          type="button"
          className="topbar__menu-btn"
          onClick={onToggleSidebar}
          aria-label="Mở thanh điều hướng"
        >
          <Menu size={20} />
        </button>
        <div className="topbar__context">
          <span className="topbar__institution">Cổng Lưu thông & Quản lý Học liệu</span>
        </div>
      </div>

      <div className="topbar__right">
        <div className="topbar__notif-wrap" ref={dropdownRef}>
          <button
            type="button"
            className="topbar__icon-btn"
            onClick={() => setIsDropdownOpen((prev) => !prev)}
            aria-label="Thông báo"
            aria-expanded={isDropdownOpen}
          >
            <Bell size={18} />
            {unreadCount > 0 && <span className="topbar__badge num">{unreadCount}</span>}
          </button>

          {isDropdownOpen && (
            <div className="notif-popover" role="region" aria-label="Danh sách thông báo">
              <div className="notif-popover__head">
                <strong>Thông báo ({unreadCount} chưa đọc)</strong>
                {unreadCount > 0 && (
                  <button type="button" className="notif-popover__mark-all" onClick={handleMarkAllRead}>
                    <CheckCheck size={14} />
                    <span>Đọc tất cả</span>
                  </button>
                )}
              </div>
              <div className="notif-popover__list">
                {notifications.length > 0 ? (
                  notifications.slice(0, 15).map((item) => (
                    <button
                      key={item.id}
                      type="button"
                      className={`notif-item ${!item.read ? 'notif-item--unread' : ''}`}
                      onClick={() => handleNotificationClick(item)}
                    >
                      <div className="notif-item__row">
                        <strong className="notif-item__title">{item.title}</strong>
                        <span className="notif-item__time">{formatRelativeTime(item.createdAt)}</span>
                      </div>
                      <p className="notif-item__msg">{item.message}</p>
                    </button>
                  ))
                ) : (
                  <div className="notif-popover__empty">Chưa có thông báo nào.</div>
                )}
              </div>
            </div>
          )}
        </div>

        <div className="topbar__user">
          <span className="topbar__avatar" aria-hidden="true">
            {avatarInitial}
          </span>
          <div className="topbar__user-meta">
            <strong>{fullName || username}</strong>
            <StatusBadge status={role} />
          </div>
        </div>

        <button type="button" className="topbar__logout" onClick={handleLogout}>
          <LogOut size={16} />
          <span>Đăng xuất</span>
        </button>
      </div>
    </header>
  );
}

export default Header;
