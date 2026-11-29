import { CheckCircle2, Circle } from 'lucide-react';
import type { DeliveryStatus, StatusHistoryEntry } from '../../types';
import { statusMeta } from '../../utils/format';
import { cn } from '../../utils/cn';

function formatWhen(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return iso;
  return date.toLocaleString(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
  });
}

/**
 * Chronological tracking trail (the API already returns oldest-first).
 * The current status is highlighted; every step shows when it happened.
 */
export function StatusTimeline({ history }: { history: StatusHistoryEntry[] }) {
  if (history.length === 0) {
    return <p className="text-sm text-slate-500">No tracking events yet.</p>;
  }
  const current: DeliveryStatus = history[history.length - 1].status;
  return (
    <ol className="relative space-y-5 border-l border-slate-200 pl-6">
      {history.map((entry) => {
        const meta = statusMeta(entry.status);
        const isCurrent = entry.status === current;
        return (
          <li key={entry.id} className="relative">
            <span
              className={cn(
                'absolute -left-[31px] flex h-6 w-6 items-center justify-center rounded-full bg-white ring-1',
                isCurrent ? 'ring-2 ring-navy-800' : 'ring-slate-200',
              )}
              aria-hidden
            >
              {isCurrent ? (
                <CheckCircle2 className="h-4 w-4 text-navy-800" />
              ) : (
                <Circle className={cn('h-3 w-3', meta.dot.replace('bg-', 'text-'))} />
              )}
            </span>
            <p className="text-sm font-medium text-navy-950">
              {meta.label}
              {isCurrent ? (
                <span className="ml-2 rounded-full bg-navy-800 px-2 py-0.5 text-[11px] font-medium text-white">
                  Current
                </span>
              ) : null}
            </p>
            {entry.description ? (
              <p className="mt-0.5 text-sm text-slate-600">{entry.description}</p>
            ) : null}
            <p className="mt-0.5 text-xs text-slate-400">
              <time dateTime={entry.changedAt}>{formatWhen(entry.changedAt)}</time>
            </p>
          </li>
        );
      })}
    </ol>
  );
}
