import { CheckCircle2, Info, X, XCircle } from 'lucide-react';
import { useToast } from '../../contexts/ToastContext';
import { cn } from '../../utils/cn';

/** Fixed toast stack (top right). Rendered once in App. */
export function ToastViewport() {
  const { toasts, dismiss } = useToast();
  return (
    <div
      aria-live="polite"
      className="pointer-events-none fixed right-4 top-4 z-50 flex w-80 max-w-[calc(100vw-2rem)] flex-col gap-2"
    >
      {toasts.map((toast) => (
        <div
          key={toast.id}
          role={toast.kind === 'error' ? 'alert' : 'status'}
          className="pointer-events-auto flex items-start gap-3 rounded-card border border-slate-200 bg-white p-4 shadow-pop"
        >
          {toast.kind === 'success' ? (
            <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-emerald-600" aria-hidden />
          ) : toast.kind === 'error' ? (
            <XCircle className="mt-0.5 h-5 w-5 shrink-0 text-rose-600" aria-hidden />
          ) : (
            <Info className="mt-0.5 h-5 w-5 shrink-0 text-accent-600" aria-hidden />
          )}
          <div className="min-w-0 flex-1">
            <p className="text-sm font-medium text-navy-950">{toast.title}</p>
            {toast.detail ? (
              <p className="mt-0.5 break-words text-sm text-slate-500">{toast.detail}</p>
            ) : null}
          </div>
          <button
            type="button"
            aria-label="Dismiss notification"
            onClick={() => dismiss(toast.id)}
            className={cn(
              'rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600',
            )}
          >
            <X className="h-4 w-4" aria-hidden />
          </button>
        </div>
      ))}
    </div>
  );
}
