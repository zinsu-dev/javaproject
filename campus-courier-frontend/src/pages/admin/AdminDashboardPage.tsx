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
import { Bike, Package, PackageCheck, Truck, UserCheck, UserPlus } from 'lucide-react';
import { useParcels } from '../../hooks/useParcels';
import { useAvailableRiders, useRiders } from '../../hooks/useRiders';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { ErrorState, SkeletonCard } from '../../components/common/States';
import { StatCard } from '../../components/dashboard/StatCard';
import { AvailabilityBadge, StatusBadge } from '../../components/common/Badge';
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
                          fill={['#0f4a46', '#d97706', '#579e8e'][index % 3]}
                        />
                      ))}
                    </Pie>
                    <Tooltip />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            </Card>
          </div>

          <div className="mt-4 grid gap-4 lg:grid-cols-3">
            <Card className="lg:col-span-2">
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

          <div className="space-y-4">
            <Card>
              <CardTitle>Quick actions</CardTitle>
              <div className="grid gap-2">
                <button
                  type="button"
                  onClick={() => navigate(paths.admin.assign)}
                  className="flex items-center gap-3 rounded-input border border-slate-200 px-3 py-2.5 text-left transition-colors hover:border-navy-700 hover:bg-navy-50/50"
                >
                  <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-navy-800 text-white">
                    <UserCheck className="h-4 w-4" aria-hidden />
                  </span>
                  <span>
                    <span className="block text-sm font-medium text-navy-950">Dispatch a rider</span>
                    <span className="block text-xs text-slate-500">Match parcels to free riders</span>
                  </span>
                </button>
                <button
                  type="button"
                  onClick={() => navigate(paths.admin.riders)}
                  className="flex items-center gap-3 rounded-input border border-slate-200 px-3 py-2.5 text-left transition-colors hover:border-navy-700 hover:bg-navy-50/50"
                >
                  <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-navy-800 text-white">
                    <Bike className="h-4 w-4" aria-hidden />
                  </span>
                  <span>
                    <span className="block text-sm font-medium text-navy-950">Provision a rider</span>
                    <span className="block text-xs text-slate-500">Login + dispatch profile</span>
                  </span>
                </button>
                <button
                  type="button"
                  onClick={() => navigate(paths.admin.deliveries)}
                  className="flex items-center gap-3 rounded-input border border-slate-200 px-3 py-2.5 text-left transition-colors hover:border-navy-700 hover:bg-navy-50/50"
                >
                  <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-navy-800 text-white">
                    <Truck className="h-4 w-4" aria-hidden />
                  </span>
                  <span>
                    <span className="block text-sm font-medium text-navy-950">Watch deliveries</span>
                    <span className="block text-xs text-slate-500">Live status across the fleet</span>
                  </span>
                </button>
              </div>
            </Card>
            <Card>
              <CardTitle
                action={
                  <Link to={paths.admin.riders} className="text-sm font-medium text-accent-700 hover:underline">
                    All riders
                  </Link>
                }
              >
                Riders on duty
              </CardTitle>
              <ul className="space-y-2">
                {(available.data ?? []).slice(0, 4).map((rider) => (
                  <li key={rider.id} className="flex items-center justify-between gap-2 text-sm">
                    <span className="truncate font-medium text-navy-950">{rider.fullName}</span>
                    <AvailabilityBadge available={rider.available} />
                  </li>
                ))}
                {(available.data ?? []).length === 0 ? (
                  <li className="py-2 text-sm text-slate-500">No riders free right now.</li>
                ) : null}
              </ul>
            </Card>
          </div>
        </div>
        </>
      )}
    </div>
  );
}
