import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { LogOut, Package } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import { paths } from '../../routes/paths';
import { cn } from '../../utils/cn';

export interface NavItem {
  to: string;
  label: string;
  icon: LucideIcon;
}

/**
 * Full-height app shell: fixed dark sidebar on desktop, slim top bar on
 * mobile. The top bar names the current section once; pages own their
 * own headings below it — no duplicated titles.
 */
export function AppShell({
  title,
  eyebrow,
  nav,
}: {
  title: string;
  eyebrow: string;
  nav: NavItem[];
}) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const initials = (user?.fullName ?? '?')
    .split(' ')
    .map((part) => part[0])
    .slice(0, 2)
    .join('')
    .toUpperCase();

  const handleLogout = () => {
    logout();
    navigate(paths.home);
  };

  return (
    <div className="min-h-screen bg-canvas lg:grid lg:grid-cols-[248px_minmax(0,1fr)]">
      {/* ------- Sidebar (desktop) ------- */}
      <aside className="hidden lg:sticky lg:top-0 lg:flex lg:h-screen lg:flex-col lg:bg-navy-950 lg:text-slate-300">
        <div className="flex items-center gap-2.5 px-5 pb-6 pt-6">
          <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-white/10 text-white">
            <Package className="h-5 w-5" aria-hidden />
          </span>
          <span className="leading-tight">
            <span className="block text-[15px] font-bold text-white">Campus Courier</span>
            <span className="block text-[11px] font-medium uppercase tracking-[0.14em] text-slate-400">
              {eyebrow}
            </span>
          </span>
        </div>

        <nav aria-label="Sections" className="flex-1 space-y-1 overflow-y-auto px-3">
          <p className="px-3 pb-1 text-[11px] font-semibold uppercase tracking-[0.14em] text-slate-500">
            Menu
          </p>
          {nav.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to.split('/').length === 3}
              className={({ isActive }) =>
                cn(
                  'group flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
                  isActive
                    ? 'bg-white text-navy-950'
                    : 'text-slate-300 hover:bg-white/5 hover:text-white',
                )
              }
            >
              <item.icon className="h-[18px] w-[18px] shrink-0" aria-hidden />
              {item.label}
            </NavLink>
          ))}
        </nav>

        <div className="border-t border-white/10 p-4">
          <div className="flex items-center gap-3">
            <span
              aria-hidden
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-accent-500 text-sm font-bold text-navy-950"
            >
              {initials}
            </span>
            <div className="min-w-0 flex-1 leading-tight">
              <p className="truncate text-sm font-semibold text-white">{user?.fullName}</p>
              <p className="text-xs capitalize text-slate-400">{user?.role.toLowerCase()}</p>
            </div>
            <button
              type="button"
              onClick={handleLogout}
              aria-label="Log out"
              title="Log out"
              className="rounded-lg p-2 text-slate-400 transition-colors hover:bg-white/10 hover:text-white"
            >
              <LogOut className="h-4 w-4" aria-hidden />
            </button>
          </div>
        </div>
      </aside>

      {/* ------- Main column ------- */}
      <div className="flex min-w-0 flex-col">
        <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/90 backdrop-blur">
          <div className="mx-auto flex h-16 max-w-6xl items-center gap-3 px-4 sm:px-6">
            <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-navy-800 text-white lg:hidden">
              <Package className="h-5 w-5" aria-hidden />
            </span>
            <div className="min-w-0 flex-1 leading-tight">
              <p className="truncate text-[15px] font-bold text-navy-950">{title}</p>
            </div>
            <button
              type="button"
              onClick={handleLogout}
              className="inline-flex items-center gap-1.5 rounded-input border border-slate-200 px-3 py-1.5 text-sm font-medium text-slate-600 hover:bg-slate-50 lg:hidden"
            >
              <LogOut className="h-4 w-4" aria-hidden />
              <span className="hidden sm:inline">Log out</span>
            </button>
          </div>
          <nav aria-label="Sections" className="border-t border-slate-100 lg:hidden">
            <div className="mx-auto flex max-w-6xl gap-1 overflow-x-auto px-4 py-2 sm:px-6">
              {nav.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to.split('/').length === 3}
                  className={({ isActive }) =>
                    cn(
                      'flex shrink-0 items-center gap-1.5 rounded-lg px-3 py-2 text-sm font-medium',
                      isActive
                        ? 'bg-navy-50 text-navy-900'
                        : 'text-slate-600 hover:bg-slate-100',
                    )
                  }
                >
                  <item.icon className="h-4 w-4" aria-hidden />
                  {item.label}
                </NavLink>
              ))}
            </div>
          </nav>
        </header>

        <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6 sm:px-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
