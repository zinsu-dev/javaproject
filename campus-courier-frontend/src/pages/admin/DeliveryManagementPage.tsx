import { useMemo, useState } from 'react';
import { useParcels } from '../../hooks/useParcels';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { EmptyState, ErrorState, SkeletonRows } from '../../components/common/States';
import { ParcelTypeBadge, StatusBadge } from '../../components/common/Badge';
import { StatusTimeline } from '../../components/tracking/StatusTimeline';
import { useParcelHistory } from '../../hooks/useParcels';
import { Field, Select } from '../../components/common/Field';
import type { DeliveryStatus, ParcelResponse } from '../../types';

/**
 * Delivery management: filter the fleet by status, inspect any parcel's
 * rider link and full history. Status changes themselves happen on the
 * parcel detail page (admin) or from the rider app.
 */
export function DeliveryManagementPage() {
  const parcels = useParcels();
  const [status, setStatus] = useState<'' | DeliveryStatus>('');
  const [selectedId, setSelectedId] = useState<string | null>(null);

  const filtered = useMemo(() => {
    const list = parcels.data ?? [];
    return (status ? list.filter((p) => p.status === status) : list).slice().reverse();
  }, [parcels.data, status]);

  const selected: ParcelResponse | undefined = (parcels.data ?? []).find(
    (p) => p.id === selectedId,
  );

  return (
    <div>
      <PageHeader
        title="Delivery management"
        subtitle="Watch the fleet move through the lifecycle, parcel by parcel."
      />
      <div className="grid gap-4 lg:grid-cols-5">
        <div className="lg:col-span-2">
          <Card>
            <div className="mb-4">
              <Field label="Filter by status">
                <Select
                  value={status}
                  onChange={(event) => {
                    setStatus(event.target.value as '' | DeliveryStatus);
                    setSelectedId(null);
                  }}
                >
                  <option value="">All statuses</option>
                  {(['PENDING', 'ASSIGNED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED'] as DeliveryStatus[]).map(
                    (value) => (
                      <option key={value} value={value}>
                        {value.replace('_', ' ')}
                      </option>
                    ),
                  )}
                </Select>
              </Field>
            </div>
            {parcels.isLoading ? (
              <SkeletonRows />
            ) : parcels.isError ? (
              <ErrorState detail="We could not load parcels." onRetry={() => parcels.refetch()} />
            ) : filtered.length === 0 ? (
              <EmptyState title="No parcels in this state" />
            ) : (
              <ul className="max-h-[480px] space-y-2 overflow-y-auto pr-1" role="listbox" aria-label="Parcels">
                {filtered.map((parcel) => (
                  <li key={parcel.id}>
                    <button
                      type="button"
                      onClick={() => setSelectedId(parcel.id)}
                      aria-current={selectedId === parcel.id}
                      className={`flex w-full items-center justify-between gap-2 rounded-input border px-3 py-2 text-left transition-colors ${
                        selectedId === parcel.id
                          ? 'border-navy-800 bg-navy-50 ring-1 ring-navy-800'
                          : 'border-slate-200 bg-white hover:border-slate-300'
                      }`}
                    >
                      <span className="min-w-0">
                        <span className="block font-mono text-[13px] font-medium text-navy-900">
                          {parcel.trackingId}
                        </span>
                        <span className="block truncate text-xs text-slate-500">
                          {parcel.pickupLocation} → {parcel.destination}
                        </span>
                      </span>
                      <StatusBadge status={parcel.status} />
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </Card>
        </div>
        <div className="lg:col-span-3">
          {!selected ? (
            <EmptyState
              title="Select a parcel"
              detail="Choose a parcel on the left to see its rider assignment and full status history."
            />
          ) : (
            <ParcelInspector parcel={selected} />
          )}
        </div>
      </div>
    </div>
  );
}

function ParcelInspector({ parcel }: { parcel: ParcelResponse }) {
  const history = useParcelHistory(parcel.id);
  return (
    <div className="grid gap-4">
      <Card>
        <CardTitle>Delivery</CardTitle>
        <dl className="space-y-2 text-sm">
          <Row label="Type">
            <ParcelTypeBadge type={parcel.parcelType} />
          </Row>
          <Row label="Status">
            <StatusBadge status={parcel.status} />
          </Row>
          <Row label="Route">
            {parcel.pickupLocation} → {parcel.destination}
          </Row>
        </dl>
      </Card>
      <Card>
        <CardTitle>History</CardTitle>
        {history.isLoading ? (
          <p className="text-sm text-slate-500">Loading…</p>
        ) : history.isError || !history.data ? (
          <ErrorState detail="Could not load history." onRetry={() => history.refetch()} />
        ) : (
          <StatusTimeline history={history.data} />
        )}
      </Card>
    </div>
  );
}

function Row({
  label,
  value,
  children,
}: {
  label: string;
  value?: string;
  children?: React.ReactNode;
}) {
  return (
    <div className="flex items-start justify-between gap-3">
      <dt className="shrink-0 text-slate-500">{label}</dt>
      <dd className="text-right font-medium text-navy-900">{children ?? value}</dd>
    </div>
  );
}
