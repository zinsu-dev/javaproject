import { useMemo, useState } from 'react';
import { useAssignRider, useParcels } from '../../hooks/useParcels';
import { useAvailableRiders } from '../../hooks/useRiders';
import { useToast } from '../../contexts/ToastContext';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { EmptyState, ErrorState, SkeletonRows } from '../../components/common/States';
import { Button } from '../../components/common/Button';
import { apiErrorMessage } from '../../utils/format';

/**
 * Dispatch board: PENDING parcels on the left, free riders on the right.
 * Selecting one of each enables Assign — the backend performs the
 * atomic link (409 when the parcel moved or the rider got busy).
 */
export function AssignRiderPage() {
  const { notify } = useToast();
  const parcels = useParcels();
  const riders = useAvailableRiders();
  const [parcelId, setParcelId] = useState<string | null>(null);
  const [riderId, setRiderId] = useState<string | null>(null);
  const assign = useAssignRider(parcelId ?? '');

  const pending = useMemo(
    () => (parcels.data ?? []).filter((p) => p.status === 'PENDING'),
    [parcels.data],
  );

  const failed = parcels.isError || riders.isError;

  const onAssign = async () => {
    if (!parcelId || !riderId) return;
    try {
      const result = await assign.mutateAsync(riderId);
      notify({
        kind: 'success',
        title: 'Rider assigned',
        detail: `${result.trackingId} → dispatched`,
      });
      setParcelId(null);
      setRiderId(null);
    } catch (error) {
      notify({
        kind: 'error',
        title: 'Assignment failed',
        detail: apiErrorMessage(error, 'The parcel or rider state changed. Refresh and retry.'),
      });
    }
  };

  return (
    <div>
      <PageHeader
        title="Assign rider"
        subtitle="Pick an unassigned parcel and a free rider — the backend links them atomically."
        action={
          <Button
            onClick={onAssign}
            disabled={!parcelId || !riderId || assign.isPending}
          >
            {assign.isPending ? 'Assigning…' : 'Assign selected pair'}
          </Button>
        }
      />
      {failed ? (
        <ErrorState
          detail="We could not load parcels or riders."
          onRetry={() => {
            void parcels.refetch();
            void riders.refetch();
          }}
        />
      ) : (
        <div className="grid gap-4 lg:grid-cols-2">
          <Card>
            <CardTitle>Unassigned parcels ({pending.length})</CardTitle>
            {parcels.isLoading ? (
              <SkeletonRows />
            ) : pending.length === 0 ? (
              <EmptyState
                title="Nothing waiting"
                detail="Every parcel currently has a rider or is past dispatch."
              />
            ) : (
              <ul className="space-y-2" role="radiogroup" aria-label="Unassigned parcels">
                {[...pending].reverse().map((parcel) => (
                  <li key={parcel.id}>
                    <button
                      type="button"
                      role="radio"
                      aria-checked={parcelId === parcel.id}
                      onClick={() => setParcelId(parcel.id)}
                      className={`flex w-full items-center justify-between gap-3 rounded-input border px-3 py-2 text-left text-sm transition-colors ${
                        parcelId === parcel.id
                          ? 'border-navy-800 bg-navy-50 ring-1 ring-navy-800'
                          : 'border-slate-200 bg-white hover:border-slate-300'
                      }`}
                    >
                      <span className="font-mono font-medium text-navy-900">
                        {parcel.trackingId}
                      </span>
                      <span className="truncate text-xs text-slate-500">
                        {parcel.pickupLocation} → {parcel.destination}
                      </span>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </Card>
          <Card>
            <CardTitle>Available riders ({(riders.data ?? []).length})</CardTitle>
            {riders.isLoading ? (
              <SkeletonRows />
            ) : (riders.data ?? []).length === 0 ? (
              <EmptyState
                title="No free riders"
                detail="All riders are busy, or none are registered yet."
              />
            ) : (
              <ul className="space-y-2" role="radiogroup" aria-label="Available riders">
                {(riders.data ?? []).map((rider) => (
                  <li key={rider.id}>
                    <button
                      type="button"
                      role="radio"
                      aria-checked={riderId === rider.id}
                      onClick={() => setRiderId(rider.id)}
                      className={`flex w-full items-center justify-between gap-3 rounded-input border px-3 py-2 text-left text-sm transition-colors ${
                        riderId === rider.id
                          ? 'border-navy-800 bg-navy-50 ring-1 ring-navy-800'
                          : 'border-slate-200 bg-white hover:border-slate-300'
                      }`}
                    >
                      <span className="font-medium text-navy-900">{rider.fullName}</span>
                      <span className="text-xs text-slate-500">{rider.phoneNumber}</span>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </Card>
        </div>
      )}
    </div>
  );
}
