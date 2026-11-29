import { Link, useNavigate } from 'react-router-dom';
import { Calculator, Clock, Package, PackageCheck, Plus, Truck } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import { useParcels } from '../../hooks/useParcels';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { ErrorState, SkeletonCard, SkeletonRows } from '../../components/common/States';
import { StatCard } from '../../components/dashboard/StatCard';
import { ParcelTable } from '../../components/parcels/ParcelTable';
import { Button } from '../../components/common/Button';
import { paths } from '../../routes/paths';

export function CustomerDashboardPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const parcels = useParcels();

  const list = parcels.data ?? [];
  const pending = list.filter((p) => p.status === 'PENDING');
  const active = list.filter((p) =>
    ['ASSIGNED', 'PICKED_UP', 'IN_TRANSIT'].includes(p.status),
  );
  const delivered = list.filter((p) => p.status === 'DELIVERED');

  return (
    <div>
      <PageHeader
        title={`Welcome, ${user?.fullName.split(' ')[0] ?? 'there'}`}
        subtitle="Here is what is happening with your parcels."
        action={
          <div className="flex gap-2">
            <Button variant="secondary" onClick={() => navigate(paths.customer.pricing)}>
              <Calculator className="h-4 w-4" aria-hidden /> Price a delivery
            </Button>
            <Button onClick={() => navigate(paths.customer.create)}>
              <Plus className="h-4 w-4" aria-hidden /> New parcel
            </Button>
          </div>
        }
      />

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {parcels.isLoading ? (
          <>
            <SkeletonCard /><SkeletonCard /><SkeletonCard /><SkeletonCard />
          </>
        ) : (
          <>
            <StatCard label="Total parcels" value={list.length} icon={Package} tone="navy" hint="Everything you have sent" />
            <StatCard label="Pending" value={pending.length} icon={Clock} tone="amber" hint="Waiting for dispatch" />
            <StatCard label="Active" value={active.length} icon={Truck} tone="blue" hint="With a rider right now" />
            <StatCard label="Delivered" value={delivered.length} icon={PackageCheck} tone="emerald" hint="Successfully handed over" />
          </>
        )}
      </div>

      <div className="mt-6">
        <Card>
          <CardTitle
            action={
              <Link to={paths.customer.history} className="text-sm font-medium text-accent-700 hover:underline">
                View all
              </Link>
            }
          >
            Recent parcels
          </CardTitle>
          {parcels.isLoading ? (
            <SkeletonRows />
          ) : parcels.isError ? (
            <ErrorState
              detail="We could not load your parcels."
              onRetry={() => parcels.refetch()}
            />
          ) : (
            <ParcelTable
              parcels={[...list].reverse().slice(0, 5)}
              details={paths.customer.parcel}
              emptyTitle="No parcels yet"
              emptyDetail="Register your first parcel and it will show up here with live tracking."
            />
          )}
        </Card>
      </div>
    </div>
  );
}
