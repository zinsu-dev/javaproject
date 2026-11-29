import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useDeleteParcel, useParcel, useParcelHistory } from '../../hooks/useParcels';
import { useToast } from '../../contexts/ToastContext';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { EmptyState, ErrorState, Spinner } from '../../components/common/States';
import { ParcelTypeBadge, StatusBadge } from '../../components/common/Badge';
import { StatusTimeline } from '../../components/tracking/StatusTimeline';
import { Button } from '../../components/common/Button';
import { formatNaira, formatWeight } from '../../utils/format';
import { apiErrorMessage } from '../../utils/format';
import { paths } from '../../routes/paths';

/** Admin parcel detail: full record, rider link, history, delete. */
export function AdminParcelPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { notify } = useToast();
  const parcel = useParcel(id);
  const history = useParcelHistory(id);
  const remove = useDeleteParcel();
  const [confirming, setConfirming] = useState(false);

  const confirmDelete = async () => {
    if (!id) return;
    try {
      await remove.mutateAsync(id);
      notify({ kind: 'success', title: 'Parcel deleted' });
      navigate(paths.admin.parcels);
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
      <PageHeader
        title={parcel.data ? `Parcel ${parcel.data.trackingId}` : 'Parcel details'}
        action={
          parcel.data ? (
            <Button variant="danger" onClick={() => setConfirming(true)}>
              Delete parcel
            </Button>
          ) : undefined
        }
      />
      {parcel.isLoading ? (
        <Spinner label="Loading parcel…" />
      ) : parcel.isError || !parcel.data ? (
        <ErrorState
          title="Parcel not found"
          detail="It may have been deleted."
          onRetry={() => parcel.refetch()}
        />
      ) : (
        <div className="grid gap-4 lg:grid-cols-5">
          <div className="lg:col-span-2">
            <Card>
              <CardTitle>Record</CardTitle>
              <dl className="space-y-2 text-sm">
                <Row label="Tracking ID">
                  <span className="font-mono">{parcel.data.trackingId}</span>
                </Row>
                <Row label="Type">
                  <ParcelTypeBadge type={parcel.data.parcelType} />
                </Row>
                <Row label="Status">
                  <StatusBadge status={parcel.data.status} />
                </Row>
                <Row label="Sender" value={parcel.data.senderName} />
                <Row label="Recipient" value={parcel.data.recipientName} />
                <Row label="Pickup" value={parcel.data.pickupLocation} />
                <Row label="Destination" value={parcel.data.destination} />
                <Row label="Weight" value={formatWeight(parcel.data.weight)} />
                <Row label="Handling fee" value={formatNaira(parcel.data.handlingFee)} />
                <Row label="Total fee" value={formatNaira(parcel.data.totalFee)} />
              </dl>
            </Card>
          </div>
          <div className="lg:col-span-3">
            <Card>
              <CardTitle>History</CardTitle>
              {history.isLoading ? (
                <Spinner label="Loading history…" />
              ) : history.isError || !history.data ? (
                <ErrorState detail="Could not load history." />
              ) : history.data.length === 0 ? (
                <EmptyState title="No events yet" />
              ) : (
                <StatusTimeline history={history.data} />
              )}
            </Card>
          </div>
        </div>
      )}
      <ConfirmDialog
        open={confirming}
        title="Delete this parcel?"
        body="Its status history is removed too. Rider profiles are never affected."
        confirmLabel="Delete parcel"
        busy={remove.isPending}
        onConfirm={confirmDelete}
        onCancel={() => setConfirming(false)}
      />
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
