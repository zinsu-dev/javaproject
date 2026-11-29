import { AlertCircle, Inbox, Loader2 } from 'lucide-react';
import type { ReactNode } from 'react';
import { cn } from '../../utils/cn';

export function Spinner({ label = 'Loading…' }: { label?: string }) {
  return (
    <div
      role="status"
      aria-label={label}
      className="flex items-center justify-center gap-2 py-10 text-sm text-slate-500"
    >
      <Loader2 className="h-5 w-5 animate-spin text-navy-700" aria-hidden />
      {label}
    </div>
  );
}

export function SkeletonRows({ rows = 4 }: { rows?: number }) {
  return (
    <div className="space-y-3" aria-hidden>
      {Array.from({ length: rows }).map((_, index) => (
        <div
          key={index}
          className="h-12 animate-pulse rounded-card bg-slate-200/70"
        />
      ))}
    </div>
  );
}

export function SkeletonCard() {
  return (
    <div className="rounded-card border border-slate-200 bg-surface p-5 shadow-card" aria-hidden>
      <div className="h-5 w-1/3 animate-pulse rounded bg-slate-200" />
      <div className="mt-3 h-8 w-1/2 animate-pulse rounded bg-slate-200" />
    </div>
  );
}

export function EmptyState({
  title,
  detail,
  action,
}: {
  title: string;
  detail?: string;
  action?: ReactNode;
}) {
  return (
    <div className="flex flex-col items-center gap-2 rounded-card border border-dashed border-slate-300 bg-white px-6 py-12 text-center">
      <Inbox className="h-8 w-8 text-slate-300" aria-hidden />
      <p className="font-medium text-navy-900">{title}</p>
      {detail ? <p className="max-w-md text-sm text-slate-500">{detail}</p> : null}
      {action}
    </div>
  );
}

export function ErrorState({
  title = 'Something went wrong',
  detail,
  onRetry,
  className,
}: {
  title?: string;
  detail?: string;
  onRetry?: () => void;
  className?: string;
}) {
  return (
    <div
      role="alert"
      className={cn(
        'flex flex-col items-center gap-2 rounded-card border border-rose-200 bg-rose-50 px-6 py-10 text-center',
        className,
      )}
    >
      <AlertCircle className="h-8 w-8 text-rose-400" aria-hidden />
      <p className="font-medium text-rose-800">{title}</p>
      {detail ? <p className="max-w-md text-sm text-rose-600">{detail}</p> : null}
      {onRetry ? (
        <button
          type="button"
          onClick={onRetry}
          className="mt-2 rounded-input bg-white px-4 py-2 text-sm font-medium text-rose-700 ring-1 ring-inset ring-rose-200 hover:bg-rose-100"
        >
          Try again
        </button>
      ) : null}
    </div>
  );
}
