import { isApiConfigured } from '../../services/api';

/**
 * Full-screen notice when the app was built/deployed without
 * VITE_API_BASE_URL. Replaces a confusing blank page or cascade of
 * failed requests with exact fix instructions.
 */
export function ConfigNotice() {
  if (isApiConfigured()) return null;
  return (
    <div className="flex min-h-screen items-center justify-center bg-canvas px-4">
      <div className="max-w-lg rounded-card border border-amber-200 bg-amber-50 p-6">
        <h1 className="text-lg font-bold text-navy-950">Backend not configured</h1>
        <p className="mt-2 text-sm text-slate-700">
          This frontend build has no API address. Set{' '}
          <code className="rounded bg-white px-1 font-mono text-[13px] ring-1 ring-inset ring-amber-200">
            VITE_API_BASE_URL
          </code>{' '}
          to your backend URL (must end with{' '}
          <code className="rounded bg-white px-1 font-mono text-[13px] ring-1 ring-inset ring-amber-200">
            /api
          </code>
          ), for example{' '}
          <code className="rounded bg-white px-1 font-mono text-[13px] ring-1 ring-inset ring-amber-200">
            https://your-backend.example.com/api
          </code>
          , then rebuild and redeploy.
        </p>
        <p className="mt-2 text-sm text-slate-700">
          On Vercel: Project → Settings → Environment Variables → add the
          variable → Redeploy. Note: a backend running on{' '}
          <code className="rounded bg-white px-1 font-mono text-[13px] ring-1 ring-inset ring-amber-200">
            localhost
          </code>{' '}
          is not reachable from a hosted frontend — the backend must be
          publicly reachable too.
        </p>
      </div>
    </div>
  );
}
