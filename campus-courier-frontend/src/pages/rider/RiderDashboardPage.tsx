import { Bike, CheckCircle2, History, Package } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import { useMyRiderParcels, useMyRiderProfile } from '../../hooks/useRiders';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { ErrorState, Spinner } from '../../components/common/States';
import { AvailabilityBadge } from '../../components/common/Badge';
import { StatCard } from '../../components/dashboard/StatCard';
import { ActiveDeliveryCard } from './ActiveDeliveryCard';

/**
 * Rider home: profile card, availability, current delivery with the next
 * allowed action, and counts. Status changes are validated backend-side.
 */
export function RiderDashboardPage() {
  const { user } = useAuth();
  const profile = useMyRiderProfile();
  const parcels = useMyRiderParcels();

  const list = parcels.data ?? [];
  const active = list.filter((p) => ['ASSIGNED', 'PICKED_UP', 'IN_TRANSIT'].includes(p.status));
  const delivered = list.filter((p) => p.status === 'DELIVERED');

  return (
    <div>
      <PageHeader
        title={`Welcome, ${user?.fullName.split(' ')[0] ?? 'rider'}`}
        subtitle="Your deliveries, availability and history."
      />
      {profile.isLoading ? (
        <Spinner label="Loading profile…" />
      ) : profile.isError || !profile.data ? (
        <ErrorState
          title="No rider profile linked"
          detail="Your login is not linked to a dispatch profile yet. Ask an administrator to link it."
          onRetry={() => profile.refetch()}
        />
      ) : (
        <>
          <section className="relative overflow-hidden rounded-2xl bg-navy-900 p-6 text-white sm:p-7">
            <Bike
              aria-hidden
              className="pointer-events-none absolute -bottom-6 -right-6 h-40 w-40 text-white/[0.07]"
            />
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div className="flex items-center gap-4">
                <span
                  aria-hidden
                  className="flex h-14 w-14 shrink-0 items-center justify-center rounded-full bg-accent-500 text-lg font-bold text-navy-950"
                >
                  {profile.data.fullName
                    .split(' ')
                    .map((part) => part[0])
                    .slice(0, 2)
                    .join('')
                    .toUpperCase()}
                </span>
                <div>
                  <p className="text-lg font-bold">{profile.data.fullName}</p>
                  <p className="text-sm text-navy-100">{profile.data.phoneNumber}</p>
                </div>
              </div>
              <AvailabilityBadge available={profile.data.available} />
            </div>
            {!profile.data.available && active.length === 0 ? (
              <p className="mt-4 rounded-input bg-white/10 px-3 py-2 text-sm text-white">
                You are marked busy but have no active parcel — finish your
                current delivery or ask dispatch to refresh your status.
              </p>
            ) : null}
          </section>

          <div className="mt-4 grid gap-4 sm:grid-cols-3">
            <StatCard label="Active deliveries" value={active.length} icon={Bike} tone="blue" />
            <StatCard label="Completed" value={delivered.length} icon={CheckCircle2} tone="emerald" />
            <StatCard label="All assigned" value={list.length} icon={Package} tone="navy" />
          </div>

          <div className="mt-4">
            <Card>
              <CardTitle>Current delivery</CardTitle>
              {parcels.isLoading ? (
                <Spinner label="Loading parcels…" />
              ) : parcels.isError ? (
                <ErrorState detail="Could not load your parcels." onRetry={() => parcels.refetch()} />
              ) : active.length === 0 ? (
                <p className="flex items-center gap-2 text-sm text-slate-500">
                  <History className="h-4 w-4" aria-hidden />
                  No active delivery. New assignments appear here automatically.
                </p>
              ) : (
                <div className="space-y-3">
                  {active.map((parcel) => (
                    <ActiveDeliveryCard key={parcel.id} parcel={parcel} />
                  ))}
                </div>
              )}
            </Card>
          </div>
        </>
      )}
    </div>
  );
}
