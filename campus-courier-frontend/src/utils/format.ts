import type { DeliveryStatus } from '../types';

/** ₦1,500.00 formatting (backend amounts arrive as JSON numbers). */
export function formatNaira(amount: number): string {
  return `₦${amount.toLocaleString('en-NG', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

export function formatWeight(weightKg: number): string {
  return `${weightKg} kg`;
}

const STATUS_META: Record<
  DeliveryStatus,
  { label: string; classes: string; dot: string }
> = {
  PENDING: {
    label: 'Pending',
    classes: 'bg-amber-50 text-amber-700 ring-amber-200',
    dot: 'bg-amber-500',
  },
  ASSIGNED: {
    label: 'Assigned',
    classes: 'bg-blue-50 text-blue-700 ring-blue-200',
    dot: 'bg-blue-500',
  },
  PICKED_UP: {
    label: 'Picked up',
    classes: 'bg-violet-50 text-violet-700 ring-violet-200',
    dot: 'bg-violet-500',
  },
  IN_TRANSIT: {
    label: 'In transit',
    classes: 'bg-sky-50 text-sky-700 ring-sky-200',
    dot: 'bg-sky-500',
  },
  DELIVERED: {
    label: 'Delivered',
    classes: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
    dot: 'bg-emerald-500',
  },
  CANCELLED: {
    label: 'Cancelled',
    classes: 'bg-rose-50 text-rose-700 ring-rose-200',
    dot: 'bg-rose-500',
  },
};

export function statusMeta(status: DeliveryStatus) {
  return STATUS_META[status];
}

/** Terminal states end the lifecycle — no further moves allowed. */
export function isTerminalStatus(status: DeliveryStatus): boolean {
  return status === 'DELIVERED' || status === 'CANCELLED';
}

/** Next action a rider may take from a given active status. */
export function nextRiderAction(
  status: DeliveryStatus,
): { status: 'PICKED_UP' | 'IN_TRANSIT' | 'DELIVERED'; label: string } | null {
  switch (status) {
    case 'ASSIGNED':
      return { status: 'PICKED_UP', label: 'Mark picked up' };
    case 'PICKED_UP':
      return { status: 'IN_TRANSIT', label: 'Mark in transit' };
    case 'IN_TRANSIT':
      return { status: 'DELIVERED', label: 'Mark delivered' };
    default:
      return null;
  }
}

/** Friendly message from an Axios-shaped API error body. */
export function apiErrorMessage(error: unknown, fallback: string): string {
  if (
    typeof error === 'object' &&
    error !== null &&
    'response' in error &&
    typeof (error as { response?: unknown }).response === 'object'
  ) {
    const data = (error as { response?: { data?: unknown } }).response?.data as
      | { message?: unknown }
      | undefined;
    if (data && typeof data.message === 'string' && data.message.length > 0) {
      return data.message;
    }
  }
  if (error instanceof Error && error.message) return error.message;
  return fallback;
}
