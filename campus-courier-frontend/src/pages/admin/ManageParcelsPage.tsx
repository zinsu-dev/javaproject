import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { useDeleteParcel, useParcels } from '../../hooks/useParcels';
import { useToast } from '../../contexts/ToastContext';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { EmptyState, ErrorState, SkeletonRows } from '../../components/common/States';
import { ParcelTypeBadge, StatusBadge } from '../../components/common/Badge';
import { Table } from '../../components/common/Table';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { Field, Input, Select } from '../../components/common/Field';
import { paths } from '../../routes/paths';
import { apiErrorMessage } from '../../utils/format';
import type { DeliveryStatus, ParcelResponse } from '../../types';

const STATUS_FILTERS: Array<'' | DeliveryStatus> = [
  '',
  'PENDING',
  'ASSIGNED',
  'PICKED_UP',
  'IN_TRANSIT',
  'DELIVERED',
  'CANCELLED',
];

/** Admin parcel browser: search, filter, inspect, delete. */
export function ManageParcelsPage() {
  const { notify } = useToast();
  const parcels = useParcels();
  const remove = useDeleteParcel();
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState<'' | DeliveryStatus>('');
  const [pendingDelete, setPendingDelete] = useState<ParcelResponse | null>(null);

  const filtered = useMemo(() => {
    const list = parcels.data ?? [];
    return list.filter((parcel) => {
      if (status && parcel.status !== status) return false;
      if (!query.trim()) return true;
      const needle = query.trim().toLowerCase();
      return (
        parcel.trackingId.toLowerCase().includes(needle) ||
        parcel.senderName.toLowerCase().includes(needle) ||
        parcel.recipientName.toLowerCase().includes(needle)
      );
    });
  }, [parcels.data, query, status]);

  const confirmDelete = async () => {
    if (!pendingDelete) return;
    try {
      await remove.mutateAsync(pendingDelete.id);
      notify({ kind: 'success', title: 'Parcel deleted' });
      setPendingDelete(null);
    } catch (error) {
      notify({
        kind: 'error',
        title: 'Delete failed',
        detail: apiErrorMessage(error, 'Please try again.'),
      });
    }
  };

  return (
    <div>
      <PageHeader title="Manage parcels" subtitle="Search, filter, inspect and delete parcels." />
      <Card>
        <div className="mb-4 grid gap-3 sm:grid-cols-2">
          <Field label="Search">
            <Input
              placeholder="Tracking ID, sender or recipient…"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
            />
          </Field>
          <Field label="Status">
            <Select
              value={status}
              onChange={(event) => setStatus(event.target.value as '' | DeliveryStatus)}
            >
              <option value="">All statuses</option>
              {STATUS_FILTERS.filter(Boolean).map((value) => (
                <option key={value} value={value}>
                  {value.replace('_', ' ')}
                </option>
              ))}
            </Select>
          </Field>
        </div>
        <CardTitle>
          {filtered.length} parcel{filtered.length === 1 ? '' : 's'}
        </CardTitle>
        {parcels.isLoading ? (
          <SkeletonRows />
        ) : parcels.isError ? (
          <ErrorState detail="We could not load parcels." onRetry={() => parcels.refetch()} />
        ) : (
          <Table<ParcelResponse>
            rows={[...filtered].reverse()}
            empty={
              <EmptyState
                title="No parcels match"
                detail="Try a different search term or status filter."
              />
            }
            columns={[
              {
                header: 'Tracking ID',
                render: (row) => (
                  <Link
                    to={paths.admin.parcel(row.id)}
                    className="font-mono text-[13px] font-medium text-accent-700 hover:underline"
                  >
                    {row.trackingId}
                  </Link>
                ),
              },
              { header: 'Type', render: (row) => <ParcelTypeBadge type={row.parcelType} /> },
              { header: 'Status', render: (row) => <StatusBadge status={row.status} /> },
              {
                header: 'Owner route',
                render: (row) => (
                  <span className="text-slate-600">
                    {row.senderName} → {row.recipientName}
                  </span>
                ),
              },
              {
                header: 'Actions',
                render: (row) => (
                  <span className="flex gap-2">
                    <Link
                      to={paths.admin.parcel(row.id)}
                      className="font-medium text-accent-700 hover:underline"
                    >
                      View
                    </Link>
                    <button
                      type="button"
                      onClick={() => setPendingDelete(row)}
                      className="font-medium text-rose-600 hover:underline"
                    >
                      Delete
                    </button>
                  </span>
                ),
              },
            ]}
          />
        )}
      </Card>
      <ConfirmDialog
        open={pendingDelete !== null}
        title="Delete this parcel?"
        body={`Parcel ${pendingDelete?.trackingId ?? ''} and its status history will be permanently removed. Rider profiles are never affected.`}
        confirmLabel="Delete parcel"
        busy={remove.isPending}
        onConfirm={confirmDelete}
        onCancel={() => setPendingDelete(null)}
      />
    </div>
  );
}
