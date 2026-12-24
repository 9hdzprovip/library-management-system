const SESSION_KEYS = ['token', 'accessToken', 'refreshToken', 'userId', 'username', 'fullName', 'role'];

export function saveSession(authPayload) {
  if (!authPayload) return;
  const accessToken = authPayload.accessToken || authPayload.token || '';
  if (accessToken) {
    localStorage.setItem('token', accessToken);
    localStorage.setItem('accessToken', accessToken);
  }
  if (authPayload.refreshToken) {
    localStorage.setItem('refreshToken', authPayload.refreshToken);
  }
  if (authPayload.userId != null) {
    localStorage.setItem('userId', String(authPayload.userId));
  }
  if (authPayload.username) {
    localStorage.setItem('username', authPayload.username);
  }
  if (authPayload.fullName) {
    localStorage.setItem('fullName', authPayload.fullName);
  }
  if (authPayload.role) {
    localStorage.setItem('role', String(authPayload.role).toUpperCase());
  }
}

export function clearSession() {
  SESSION_KEYS.forEach((key) => localStorage.removeItem(key));
}

export function getSession() {
  const token = localStorage.getItem('accessToken') || localStorage.getItem('token') || '';
  const refreshToken = localStorage.getItem('refreshToken') || '';
  const role = (localStorage.getItem('role') || 'USER').toUpperCase();
  const username = localStorage.getItem('username') || '';
  const fullName = localStorage.getItem('fullName') || username;
  const userId = localStorage.getItem('userId');
  return { token, refreshToken, role, username, fullName, userId };
}

export function isStaffRole(role) {
  const r = (role || '').toUpperCase();
  return r === 'ADMIN' || r === 'LIBRARIAN';
}

export function isAdminRole(role) {
  return (role || '').toUpperCase() === 'ADMIN';
}
