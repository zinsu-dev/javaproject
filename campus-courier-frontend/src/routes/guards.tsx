import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import type { UserRole } from '../types';
import { paths } from './paths';

/** Any logged-in user. Shows a loading state while the session rehydrates. */
export function RequireAuth() {
  const { user, isLoading } = useAuth();
  const location = useLocation();
  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-canvas">
        <p className="text-sm text-slate-500">Restoring your session…</p>
      </div>
    );
  }
  if (!user) {
    return <Navigate to={paths.login} replace state={{ from: location.pathname }} />;
  }
  return <Outlet />;
}

/**
 * Role gate. Frontend guards are UX only — every permission is ALSO
 * enforced by the backend (401/403), which is the real security boundary.
 */
export function RequireRole({ roles }: { roles: UserRole[] }) {
  const { user, isLoading } = useAuth();
  const location = useLocation();
  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-canvas">
        <p className="text-sm text-slate-500">Restoring your session…</p>
      </div>
    );
  }
  if (!user) {
    return <Navigate to={paths.login} replace state={{ from: location.pathname }} />;
  }
  if (!roles.includes(user.role)) {
    return <Navigate to={homeFor(user.role)} replace />;
  }
  return <Outlet />;
}

export function homeFor(role: UserRole): string {
  switch (role) {
    case 'ADMIN':
      return paths.admin.root;
    case 'RIDER':
      return paths.rider.root;
    case 'CUSTOMER':
    default:
      return paths.customer.root;
  }
}
