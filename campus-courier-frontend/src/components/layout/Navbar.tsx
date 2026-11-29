import { Link, NavLink, useNavigate } from 'react-router-dom';
import { Package } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import { homeFor } from '../../routes/guards';
import { paths } from '../../routes/paths';
import { Button } from '../common/Button';
import { cn } from '../../utils/cn';

/** Public marketing navbar. Authed users get a dashboard shortcut. */
export function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  return (
    <header className="sticky top-0 z-40 border-b border-slate-200 bg-white/90 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6">
        <Link to={paths.home} className="flex items-center gap-2">
          <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-navy-800 text-white">
            <Package className="h-5 w-5" aria-hidden />
          </span>
          <span className="text-lg font-bold tracking-tight text-navy-950">
            Campus Courier
          </span>
        </Link>
        <nav className="hidden items-center gap-6 text-sm font-medium text-slate-600 md:flex">
          <a href="#how-it-works" className="hover:text-navy-800">How it works</a>
          <a href="#services" className="hover:text-navy-800">Services</a>
          <a href="#track" className="hover:text-navy-800">Track</a>
        </nav>
        <div className="flex items-center gap-2">
          {user ? (
            <>
              <Button variant="ghost" size="sm" onClick={() => navigate(homeFor(user.role))}>
                Dashboard
              </Button>
              <Button
                variant="secondary"
                size="sm"
                onClick={() => {
                  logout();
                  navigate(paths.home);
                }}
              >
                Log out
              </Button>
            </>
          ) : (
            <>
              <NavLink
                to={paths.login}
                className={({ isActive }) =>
                  cn(
                    'rounded-input px-3 py-1.5 text-sm font-medium',
                    isActive ? 'text-navy-900' : 'text-slate-600 hover:text-navy-800',
                  )
                }
              >
                Log in
              </NavLink>
              <Button size="sm" onClick={() => navigate(paths.register)}>
                Sign up
              </Button>
            </>
          )}
        </div>
      </div>
    </header>
  );
}

export function Footer() {
  return (
    <footer className="border-t border-slate-200 bg-white">
      <div className="mx-auto flex max-w-6xl flex-col gap-2 px-4 py-8 text-sm text-slate-500 sm:flex-row sm:items-center sm:justify-between sm:px-6">
        <p className="flex items-center gap-2">
          <Package className="h-4 w-4 text-navy-700" aria-hidden />
          <span className="font-medium text-navy-900">Campus Courier</span>
          · fast, tracked deliveries across campus.
        </p>
        <p>Built for students, lecturers and staff.</p>
      </div>
    </footer>
  );
}
