import type { DeliveryStatus, ParcelType, UserRole } from '../../types';
import { statusMeta } from '../../utils/format';
import { cn } from '../../utils/cn';

export function StatusBadge({ status }: { status: DeliveryStatus }) {
  const meta = statusMeta(status);
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset',
        meta.classes,
      )}
    >
      <span className={cn('h-1.5 w-1.5 rounded-full', meta.dot)} aria-hidden />
      {meta.label}
    </span>
  );
}

const PARCEL_TYPE_LABEL: Record<ParcelType, string> = {
  DOCUMENT: 'Document',
  FRAGILE: 'Fragile',
  BULK: 'Bulk freight',
};

export function ParcelTypeBadge({ type }: { type: ParcelType }) {
  return (
    <span className="inline-flex items-center rounded-full bg-navy-50 px-2.5 py-0.5 text-xs font-medium text-navy-800 ring-1 ring-inset ring-navy-100">
      {PARCEL_TYPE_LABEL[type]}
    </span>
  );
}

const ROLE_STYLES: Record<UserRole, string> = {
  ADMIN: 'bg-navy-800 text-white',
  RIDER: 'bg-accent-100 text-accent-700',
  CUSTOMER: 'bg-slate-100 text-slate-700',
};

export function RoleBadge({ role }: { role: UserRole }) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium',
        ROLE_STYLES[role],
      )}
    >
      {role.charAt(0) + role.slice(1).toLowerCase()}
    </span>
  );
}

export function AvailabilityBadge({ available }: { available: boolean }) {
  return available ? (
    <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-medium text-emerald-700 ring-1 ring-inset ring-emerald-200">
      <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" aria-hidden />
      Available
    </span>
  ) : (
    <span className="inline-flex items-center gap-1.5 rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-600 ring-1 ring-inset ring-slate-200">
      <span className="h-1.5 w-1.5 rounded-full bg-slate-400" aria-hidden />
      Busy
    </span>
  );
}
