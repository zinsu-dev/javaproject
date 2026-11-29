import { Link } from 'react-router-dom';
import { PackageSearch } from 'lucide-react';
import { paths } from '../../routes/paths';

export function NotFoundPage() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center gap-3 bg-canvas px-4 text-center">
      <PackageSearch className="h-12 w-12 text-slate-300" aria-hidden />
      <h1 className="text-2xl font-bold text-navy-950">Page not found</h1>
      <p className="max-w-md text-sm text-slate-500">
        The page you are looking for does not exist or you do not have
        access to it.
      </p>
      <Link
        to={paths.home}
        className="mt-2 rounded-input bg-navy-800 px-4 py-2 text-sm font-medium text-white hover:bg-navy-700"
      >
        Back to home
      </Link>
    </div>
  );
}
