import { Navigate, Outlet } from 'react-router-dom';
import { getSession } from '../utils/session';

function ProtectedRoute({ children, allowedRoles = [] }) {
  const { token, role } = getSession();

  if (!token) {
    return <Navigate to="/login" replace />;
  }

  if (allowedRoles.length > 0 && !allowedRoles.includes(role)) {
    return <Navigate to="/unauthorized" replace />;
  }

  return children || <Outlet />;
}

export default ProtectedRoute;
