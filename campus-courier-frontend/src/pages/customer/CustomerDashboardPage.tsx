import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, Calculator, Clock, Package, PackageCheck, Plus, Radar, Search, Truck } from 'lucide-react';
import { useState } from 'react';
import { useAuth } from '../../contexts/AuthContext';
import { useParcels } from '../../hooks/useParcels';
import { usePricingRates } from '../../hooks/usePricing';
import { Card, CardTitle } from '../../components/common/Card';
import { ErrorState, SkeletonRows } from '../../components/common/States';
import { StatCard } from '../../components/dashboard/StatCard';
import { ParcelTable } from '../../components/parcels/ParcelTable';
import { Button } from '../../components/common/Button';
import { paths } from '../../routes/paths';
import { formatNaira } from '../../utils/format';

export function CustomerDashboardPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const parcels = useParcels();
  const rates = usePricingRates();
  const [trackingCode, setTrackingCode] = useState('');

  const list = parcels.data ?? [];
  const pending = list.filter((p) => p.status === 'PENDING');
  const active = list.filter((p) =>
    ['ASSIGNED', 'PICKED_UP', 'IN_TRANSIT'].includes(p.status),
  );
  const delivered = list.filter((p) => p.status === 'DELIVERED');

  return (
    <div>
      {/* Hero band */}
      <section className="relative overflow-hidden rounded-2xl bg-navy-900 p-6 text-white sm:p-8">
        <Package
          aria-hidden
          className="pointer-events-none absolute -right-8 -top-8 h-48 w-48 text-white/[0.07]"
        />
        <p className="text-xs font-semibold uppercase tracking-[0.16em] text-navy-200">
          Good {daypart()}, {user?.fullName.split(' ')[0] ?? 'there'}
        </p>
        <h1 className="mt-1 max-w-lg text-2xl font-bold tracking-tight sm:text-3xl">
          {active.length > 0
            ? `${active.length} parcel${active.length === 1 ? '' : 's'} on the move`
            : pending.length > 0
              ? 'Riders are being lined up for you'
              : 'Ready when you are — send your first parcel'}
        </h1>
        <p className="mt-2 max-w-md text-sm text-navy-100">
          Register in under a minute, track every handover, and always know
          the exact price before you commit.
        </p>
        <form
          className="mt-5 flex max-w-md gap-2"
          role="search"
          onSubmit={(event) => {
            event.preventDefault();
            const code = trackingCode.trim().toUpperCase();
            if (code) navigate(`${paths.customer.track}?code=${encodeURIComponent(code)}`);
          }}
        >
          <label htmlFor="dashboard-tracking" className="sr-only">
            Track by code
          </label>
          <div className="relative flex-1">
            <Search
              className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400"
              aria-hidden
            />
            <input
              id="dashboard-tracking"
              value={trackingCode}
              onChange={(event) => setTrackingCode(event.target.value)}
              placeholder="Track by code — e.g. CC-XXXXXXXX"
              className="w-full rounded-input border-0 bg-white py-2.5 pl-9 pr-3 font-mono text-sm text-navy-950 placeholder:font-sans placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-accent-500"
            />
          </div>
          <Button
            type="submit"
            variant="secondary"
            className="border-0 bg-white text-navy-900 hover:bg-navy-50"
          >
            Track
          </Button>
        </form>
        <div className="mt-4 flex flex-wrap gap-2">
          <Button
            variant="secondary"
            className="border-0"
            onClick={() => navigate(paths.customer.create)}
          >
            <Plus className="h-4 w-4" aria-hidden /> New parcel
          </Button>
          <Button
            variant="ghost"
            className="text-white hover:bg-white/10 hover:text-white"
            onClick={() => navigate(paths.customer.pricing)}
          >
            <Calculator className="h-4 w-4" aria-hidden /> Get a price
            <ArrowRight className="h-4 w-4" aria-hidden />
          </Button>
        </div>
      </section>

      {/* KPIs */}
      <div className="mt-4 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Total parcels" value={list.length} icon={Package} tone="navy" hint="Everything you have sent" />
        <StatCard label="Pending" value={pending.length} icon={Clock} tone="amber" hint="Waiting for dispatch" />
        <StatCard label="Active" value={active.length} icon={Truck} tone="blue" hint="With a rider right now" />
        <StatCard label="Delivered" value={delivered.length} icon={PackageCheck} tone="emerald" hint="Successfully handed over" />
      </div>

      {/* Content grid */}
      <div className="mt-4 grid gap-4 lg:grid-cols-3">
        <div className="lg:col-span-2">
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

        <div className="space-y-4">
          <Card>
            <CardTitle>Quick actions</CardTitle>
            <div className="grid gap-2">
              <QuickLink to={paths.customer.create} icon={Plus} label="Register a parcel" hint="Get a tracking code instantly" />
              <QuickLink to={paths.customer.track} icon={Radar} label="Track a parcel" hint="Live status + full history" />
              <QuickLink to={paths.customer.pricing} icon={Calculator} label="Get a price quote" hint="Handling + weight + distance" />
              <QuickLink to={paths.customer.history} icon={Clock} label="Parcel history" hint="Everything you have sent" />
            </div>
          </Card>
          <Card>
            <CardTitle>Today&apos;s rates</CardTitle>
            {rates.isLoading ? (
              <p className="text-sm text-slate-500">Loading rates…</p>
            ) : rates.isError || !rates.data ? (
              <p className="text-sm text-slate-500">Rates unavailable right now.</p>
            ) : (
              <dl className="space-y-1.5 text-sm">
                <RateRow label="Per kilogram" value={formatNaira(rates.data.weightRatePerKg)} />
                <RateRow label="Per kilometre" value={formatNaira(rates.data.distanceRatePerKm)} />
                <RateRow label="Express surcharge" value={`${rates.data.expressSurchargePercentage}%`} />
              </dl>
            )}
            <Button variant="secondary" size="sm" className="mt-4 w-full" onClick={() => navigate(paths.customer.pricing)}>
              Price a delivery <ArrowRight className="h-4 w-4" aria-hidden />
            </Button>
          </Card>
        </div>
      </div>
    </div>
  );
}

function daypart(): string {
  const hour = new Date().getHours();
  if (hour < 12) return 'morning';
  if (hour < 17) return 'afternoon';
  return 'evening';
}

function QuickLink({
  to,
  icon: Icon,
  label,
  hint,
}: {
  to: string;
  icon: typeof Plus;
  label: string;
  hint: string;
}) {
  return (
    <Link
      to={to}
      className="group flex items-center gap-3 rounded-input border border-slate-200 px-3 py-2.5 transition-colors hover:border-navy-700 hover:bg-navy-50/50"
    >
      <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-navy-800 text-white transition-colors group-hover:bg-navy-700">
        <Icon className="h-4 w-4" aria-hidden />
      </span>
      <span className="min-w-0">
        <span className="block text-sm font-medium text-navy-950">{label}</span>
        <span className="block truncate text-xs text-slate-500">{hint}</span>
      </span>
      <ArrowRight className="ml-auto h-4 w-4 shrink-0 text-slate-300 transition-transform group-hover:translate-x-0.5 group-hover:text-navy-700" aria-hidden />
    </Link>
  );
}

function RateRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-center justify-between">
      <dt className="text-slate-500">{label}</dt>
      <dd className="font-medium text-navy-950">{value}</dd>
    </div>
  );
}
