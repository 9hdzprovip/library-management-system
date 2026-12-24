import { useEffect, useState } from 'react';
import { Outlet } from 'react-router-dom';
import userApi from '../api/userApi';
import Header from '../components/layout/Header/Header';
import Sidebar from '../components/layout/Sidebar/Sidebar';
import { getSession, saveSession } from '../utils/session';
import './AdminLayout.css';

function AdminLayout() {
  const [mobileSidebarOpen, setMobileSidebarOpen] = useState(false);
  const [sessionRev, setSessionRev] = useState(0);

  useEffect(() => {
    let active = true;
    userApi
      .getMe()
      .then((me) => {
        if (!active || !me) return;
        const current = getSession();
        const nextRole = String(me.role || '').toUpperCase();
        if (
          (nextRole && nextRole !== current.role) ||
          (me.fullName && me.fullName !== current.fullName)
        ) {
          saveSession({
            userId: me.id,
            username: me.username,
            fullName: me.fullName,
            role: nextRole,
          });
          setSessionRev((v) => v + 1);
        }
      })
      .catch(() => {
        // 401 refresh/redirect is handled by axiosClient
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="app-shell" data-session-rev={sessionRev}>
      <Sidebar
        mobileOpen={mobileSidebarOpen}
        onClose={() => setMobileSidebarOpen(false)}
      />
      <div className="app-shell__main">
        <Header onToggleSidebar={() => setMobileSidebarOpen((v) => !v)} />
        <main className="app-shell__content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

export default AdminLayout;
