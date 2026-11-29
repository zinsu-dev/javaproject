import { useParcels } from '../../hooks/useParcels';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { ErrorState, SkeletonRows } from '../../components/common/States';
import { ParcelTable } from '../../components/parcels/ParcelTable';
import { paths } from '../../routes/paths';

/** Every parcel the customer has registered. */
export function ParcelHistoryPage() {
  const parcels = useParcels();

  return (
    <div>
      <PageHeader
        title="Parcel history"
        subtitle="Everything you have sent, newest last — open any row for details."
      />
      <Card>
        <CardTitle>All parcels</CardTitle>
        {parcels.isLoading ? (
          <SkeletonRows />
        ) : parcels.isError ? (
          <ErrorState
            detail="We could not load your parcel history."
            onRetry={() => parcels.refetch()}
          />
        ) : (
          <ParcelTable
            parcels={[...(parcels.data ?? [])].reverse()}
            details={paths.customer.parcel}
            emptyTitle="No parcels yet"
            emptyDetail="Your sent parcels will appear here with their current statuses."
          />
        )}
      </Card>
    </div>
  );
}
