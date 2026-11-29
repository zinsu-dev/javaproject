import { useState } from 'react';
import { useChangeStatus } from '../../hooks/useParcels';
import { useToast } from '../../contexts/ToastContext';
import { ParcelTypeBadge, StatusBadge } from '../../components/common/Badge';
import { Button } from '../../components/common/Button';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { apiErrorMessage, isTerminalStatus, nextRiderAction } from '../../utils/format';
import type { ParcelResponse } from '../../types';

/**
 * One active parcel with its next legal action. The button label comes
 * from the lifecycle; the backend re-validates (never trust the UI).
 * Delivered/cancelled parcels show a read-only completed state.
 */
export function ActiveDeliveryCard({ parcel }: { parcel: ParcelResponse }) {
  const { notify } = useToast();
  const change = useChangeStatus(parcel.id);
  const [confirming, setConfirming] = useState(false);

  const next = nextRiderAction(parcel.status);
  const terminal = isTerminalStatus(parcel.status);

  const apply = async (withNote: string | undefined) => {
    if (!next) return;
    try {
      await change.mutateAsync({ status: next.status, description: withNote });
      notify({ kind: 'success', title: `Marked ${next.status.replace('_', ' ').toLowerCase()}` });
      setConfirming(false);
    } catch (error) {
      notify({
        kind: 'error',
        title: 'Status update failed',
        detail: apiErrorMessage(error, 'The backend rejected this transition.'),
      });
    }
  };

  return (
    <div className="flex flex-wrap items-center justify-between gap-3 rounded-input border border-slate-200 px-4 py-3">
      <div className="min-w-0">
        <p className="font-mono text-sm font-medium text-navy-900">{parcel.trackingId}</p>
        <p className="truncate text-xs text-slate-500">
          {parcel.pickupLocation} → {parcel.destination}
        </p>
        <div className="mt-1.5 flex flex-wrap gap-1.5">
          <ParcelTypeBadge type={parcel.parcelType} />
          <StatusBadge status={parcel.status} />
        </div>
      </div>
      {!terminal && next ? (
        <Button size="sm" disabled={change.isPending} onClick={() => setConfirming(true)}>
          {change.isPending ? 'Working…' : next.label}
        </Button>
      ) : (
        <span className="text-xs text-slate-400">Completed</span>
      )}
      <ConfirmDialog
        open={confirming}
        title={next ? next.label : 'Update status'}
        body={`Parcel ${parcel.trackingId} moves to ${next?.status.replace('_', ' ')}. This is recorded permanently in the tracking history.`}
        confirmLabel="Confirm"
        busy={change.isPending}
        onConfirm={() => apply(undefined)}
        onCancel={() => setConfirming(false)}
      />
    </div>
  );
}
