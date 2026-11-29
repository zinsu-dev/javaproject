import { useParams } from 'react-router-dom';
import { useParcel, useParcelHistory } from '../../hooks/useParcels';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { EmptyState, ErrorState, Spinner } from '../../components/common/States';
import { ParcelTypeBadge, StatusBadge } from '../../components/common/Badge';
import { StatusTimeline } from '../../components/tracking/StatusTimeline';
import { formatNaira, formatWeight } from '../../utils/format';

/** Single-parcel detail: same data as tracking, reached from lists. */
export function CustomerParcelPage() {
  const { id } = useParams<{ id: string }>();
  const parcel = useParcel(id);
  const history = useParcelHistory(id);

  return (
    <div>
      <PageHeader
        title={parcel.data ? `Parcel ${parcel.data.trackingId}` : 'Parcel details'}
        subtitle="Status, delivery details and full history."
      />
      {parcel.isLoading ? (
        <Spinner label="Loading parcel…" />
      ) : parcel.isError || !parcel.data ? (
        <ErrorState
          title="Parcel not found"
          detail="It may have been deleted, or it belongs to another account."
          onRetry={() => parcel.refetch()}
        />
      ) : (
        <div className="grid gap-4 lg:grid-cols-5">
          <div className="lg:col-span-2">
            <Card>
              <CardTitle>Details</CardTitle>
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
                <Row
                  label="Route"
                  value={`${parcel.data.pickupLocation} → ${parcel.data.destination}`}
                />
                <Row label="Sender" value={parcel.data.senderName} />
                <Row label="Recipient" value={parcel.data.recipientName} />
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
                <ErrorState detail="Could not load the status history." />
              ) : history.data.length === 0 ? (
                <EmptyState title="No events yet" />
              ) : (
                <StatusTimeline history={history.data} />
              )}
            </Card>
          </div>
        </div>
      )}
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
