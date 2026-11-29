import { Link } from 'react-router-dom';
import {
  Bar,
  BarChart,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { Bike, Package, PackageCheck, Truck, UserPlus } from 'lucide-react';
import { useParcels } from '../../hooks/useParcels';
import { useAvailableRiders, useRiders } from '../../hooks/useRiders';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { ErrorState, SkeletonCard } from '../../components/common/States';
import { StatCard } from '../../components/dashboard/StatCard';
import { StatusBadge } from '../../components/common/Badge';
import { paths } from '../../routes/paths';
import { Button } from '../../components/common/Button';
import { useNavigate } from 'react-router-dom';
import type { DeliveryStatus } from '../../types';

const STATUS_COLORS: Record<DeliveryStatus, string> = {
  PENDING: '#f59e0b',
  ASSIGNED: '#2563eb',
  PICKED_UP: '#8b5cf6',
  IN_TRANSIT: '#0ea5e9',
  DELIVERED: '#10b981',
  CANCELLED: '#f43f5e',
};

export function AdminDashboardPage() {
  const navigate = useNavigate();
  const parcels = useParcels();
  const riders = useRiders();
  const available = useAvailableRiders();

  const list = parcels.data ?? [];
  const byStatus = (Object.keys(STATUS_COLORS) as DeliveryStatus[]).map((status) => ({
    name: status.replace('_', ' '),
    value: list.filter((p) => p.status === status).length,
  }));
  const typeBreakdown = (['DOCUMENT', 'FRAGILE', 'BULK'] as const).map((type) => ({
    name: type.charAt(0) + type.slice(1).toLowerCase(),
    value: list.filter((p) => p.parcelType === type).length,
  }));

  const loading = parcels.isLoading || riders.isLoading || available.isLoading;
  const failed = parcels.isError || riders.isError || available.isError;

  return (
    <div>
      <PageHeader
        title="Operations overview"
        subtitle="Live picture of parcels, riders and deliveries."
        action={
          <div className="flex gap-2">
            <Button variant="secondary" onClick={() => navigate(paths.admin.assign)}>
              Assign rider
            </Button>
            <Button onClick={() => navigate(paths.admin.riders)}>
              <UserPlus className="h-4 w-4" aria-hidden /> New rider login
            </Button>
          </div>
        }
      />

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <SkeletonCard /><SkeletonCard /><SkeletonCard /><SkeletonCard />
        </div>
      ) : failed ? (
        <ErrorState
          detail="We could not load the dashboard data."
          onRetry={() => {
            void parcels.refetch();
            void riders.refetch();
            void available.refetch();
          }}
        />
      ) : (
        <>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard label="Total parcels" value={list.length} icon={Package} tone="navy" />
            <StatCard
              label="Pending"
              value={list.filter((p) => p.status === 'PENDING').length}
              icon={Package}
              tone="amber"
            />
            <StatCard
              label="In transit"
              value={list.filter((p) => p.status === 'IN_TRANSIT').length}
              icon={Truck}
              tone="blue"
            />
            <StatCard
              label="Delivered"
              value={list.filter((p) => p.status === 'DELIVERED').length}
              icon={PackageCheck}
              tone="emerald"
            />
          </div>
          <div className="mt-4 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard
              label="Riders"
              value={(riders.data ?? []).length}
              icon={Bike}
              tone="navy"
            />
            <StatCard
              label="Available riders"
              value={(available.data ?? []).length}
              icon={Bike}
              tone="emerald"
              hint="Free for dispatch"
            />
          </div>

          <div className="mt-4 grid gap-4 lg:grid-cols-2">
            <Card>
              <CardTitle>Parcels by status</CardTitle>
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={byStatus} margin={{ left: -20 }}>
                    <XAxis dataKey="name" tick={{ fontSize: 11 }} interval={0} angle={-15} dy={8} height={50} />
                    <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                    <Tooltip />
                    <Bar dataKey="value" radius={[6, 6, 0, 0]}>
                      {byStatus.map((entry, index) => (
                        <Cell
                          key={entry.name}
                          fill={STATUS_COLORS[Object.keys(STATUS_COLORS)[index] as DeliveryStatus]}
                        />
                      ))}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </Card>
            <Card>
              <CardTitle>Parcels by type</CardTitle>
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={typeBreakdown}
                      dataKey="value"
                      nameKey="name"
                      innerRadius={55}
                      outerRadius={90}
                      paddingAngle={3}
                      label
                    >
                      {typeBreakdown.map((entry, index) => (
                        <Cell
                          key={entry.name}
                          fill={['#1b2a4a', '#2563eb', '#38bdf8'][index % 3]}
                        />
                      ))}
                    </Pie>
                    <Tooltip />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            </Card>
          </div>

          <Card className="mt-4">
            <CardTitle
              action={
                <Link to={paths.admin.parcels} className="text-sm font-medium text-accent-700 hover:underline">
                  Manage parcels
                </Link>
              }
            >
              Latest parcels
            </CardTitle>
            <ul className="divide-y divide-slate-100">
              {[...list].reverse().slice(0, 5).map((parcel) => (
                <li key={parcel.id} className="flex items-center justify-between gap-3 py-2.5">
                  <div className="min-w-0">
                    <Link
                      to={paths.admin.parcel(parcel.id)}
                      className="font-mono text-[13px] font-medium text-accent-700 hover:underline"
                    >
                      {parcel.trackingId}
                    </Link>
                    <p className="truncate text-xs text-slate-500">
                      {parcel.pickupLocation} → {parcel.destination}
                    </p>
                  </div>
                  <StatusBadge status={parcel.status} />
                </li>
              ))}
              {list.length === 0 ? (
                <li className="py-6 text-center text-sm text-slate-500">
                  No parcels registered yet.
                </li>
              ) : null}
            </ul>
          </Card>
        </>
      )}
    </div>
  );
}
