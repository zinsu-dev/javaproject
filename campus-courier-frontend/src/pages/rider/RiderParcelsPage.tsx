import { useMyRiderParcels } from '../../hooks/useRiders';
import { Card, PageHeader } from '../../components/common/Card';
import { EmptyState, ErrorState, Spinner } from '../../components/common/States';
import { ActiveDeliveryCard } from './ActiveDeliveryCard';
import { StatusTimeline } from '../../components/tracking/StatusTimeline';
import { useParcelHistory } from '../../hooks/useParcels';
import { ParcelTypeBadge, StatusBadge } from '../../components/common/Badge';

/** All parcels ever assigned to the rider, newest first area. */
export function RiderParcelsPage() {
  const parcels = useMyRiderParcels();

  return (
    <div>
      <PageHeader
        title="My parcels"
        subtitle="Everything assigned to you — active first, then history."
      />
      {parcels.isLoading ? (
        <Spinner label="Loading parcels…" />
      ) : parcels.isError ? (
        <ErrorState detail="Could not load your parcels." onRetry={() => parcels.refetch()} />
      ) : (parcels.data ?? []).length === 0 ? (
        <EmptyState
          title="No assignments yet"
          detail="When dispatch assigns you a parcel, it appears here with its next action."
        />
      ) : (
        <div className="grid gap-4 lg:grid-cols-2">
          {[...(parcels.data ?? [])].reverse().map((parcel) => (
            <RiderParcelCard key={parcel.id} parcel={parcel} />
          ))}
        </div>
      )}
    </div>
  );
}

import type { ParcelResponse } from '../../types';

function RiderParcelCard({ parcel }: { parcel: ParcelResponse }) {
  const history = useParcelHistory(parcel.id);
  const isActive = ['ASSIGNED', 'PICKED_UP', 'IN_TRANSIT'].includes(parcel.status);

  return (
    <Card>
      {isActive ? (
        <ActiveDeliveryCard parcel={parcel} />
      ) : (
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="font-mono text-sm font-medium text-navy-900">{parcel.trackingId}</p>
            <p className="truncate text-xs text-slate-500">
              {parcel.pickupLocation} → {parcel.destination}
            </p>
            <div className="mt-1.5 flex flex-wrap gap-1.5">
              <ParcelTypeBadge type={parcel.parcelType} />
              <StatusBadge status={parcel.status} />
            </div>
          </div>
        </div>
      )}
      <details className="mt-3 rounded-input bg-slate-50 px-3 py-2 text-sm">
        <summary className="cursor-pointer font-medium text-navy-800">View history</summary>
        <div className="pt-3">
          {history.isLoading ? (
            <Spinner label="Loading history…" />
          ) : history.isError || !history.data ? (
            <ErrorState detail="Could not load history." />
          ) : (
            <StatusTimeline history={history.data} />
          )}
        </div>
      </details>
    </Card>
  );
}
