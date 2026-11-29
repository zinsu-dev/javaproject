import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  ArrowRight,
  Bike,
  Calculator,
  ClipboardCheck,
  MapPin,
  Package,
  PackageCheck,
  Route,
  Search,
  ShieldCheck,
} from 'lucide-react';
import { Footer, Navbar } from '../../components/layout/Navbar';
import { Button } from '../../components/common/Button';
import { paths } from '../../routes/paths';
import { useAuth } from '../../contexts/AuthContext';
import { homeFor } from '../../routes/guards';

const STEPS = [
  {
    number: '01',
    icon: ClipboardCheck,
    title: 'Register your parcel',
    detail: 'Enter sender, recipient, locations and weight. You get a CC-XXXXXXXX tracking code instantly.',
  },
  {
    number: '02',
    icon: Bike,
    title: 'We dispatch a rider',
    detail: 'An available campus rider is assigned and your parcel moves from PENDING to ASSIGNED.',
  },
  {
    number: '03',
    icon: Route,
    title: 'Follow every step',
    detail: 'Watch PICKED_UP → IN_TRANSIT → DELIVERED with timestamps, right up to handover.',
  },
];

const RATES = [
  { name: 'Documents', fee: '₦500', detail: 'Letters, forms, certificates', example: 'flat handling' },
  { name: 'Fragile', fee: '₦1,500', detail: 'Glass, electronics, breakables', example: 'flat handling' },
  { name: 'Bulk freight', fee: '₦3,000', detail: 'Move-out boxes, department equipment', example: 'flat handling' },
];

/**
 * Public landing page: one story top to bottom — what it is, how to
 * track, how it works, what it costs, how to start. Fees shown are the
 * real backend handling fees, not marketing copy.
 */
export function LandingPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [trackingCode, setTrackingCode] = useState('');

  const startTracking = (event: React.FormEvent) => {
    event.preventDefault();
    const code = trackingCode.trim();
    if (!code) return;
    if (user) {
      navigate(`${paths.customer.track}?code=${encodeURIComponent(code)}`);
    } else {
      navigate(paths.login, { state: { from: paths.customer.track, code } });
    }
  };

  return (
    <div className="min-h-screen bg-white">
      <Navbar />

      {/* ---------- Hero: centered, single column ---------- */}
      <section className="border-b border-slate-100 bg-gradient-to-b from-navy-50 to-white">
        <div className="mx-auto max-w-3xl px-4 pb-12 pt-14 text-center sm:px-6 sm:pt-20">
          <p className="inline-flex items-center gap-2 rounded-full bg-navy-800 px-3 py-1 text-xs font-medium text-white">
            <Package className="h-3.5 w-3.5" aria-hidden />
            Campus delivery, tracked end-to-end
          </p>
          <h1 className="mt-4 text-4xl font-bold tracking-tight text-navy-950 sm:text-5xl">
            Send it across campus.
            <br />
            Track every step.
          </h1>
          <p className="mx-auto mt-4 max-w-xl text-lg text-slate-600">
            Documents, fragile items and bulk freight — registered in
            seconds, dispatched to verified riders, tracked to handover.
          </p>
          <div className="mt-6 flex flex-wrap justify-center gap-3">
            {user ? (
              <Button onClick={() => navigate(homeFor(user.role))}>
                Open dashboard <ArrowRight className="h-4 w-4" aria-hidden />
              </Button>
            ) : (
              <>
                <Button onClick={() => navigate(paths.register)}>
                  Get started <ArrowRight className="h-4 w-4" aria-hidden />
                </Button>
                <Button variant="secondary" onClick={() => navigate(paths.login)}>
                  Log in
                </Button>
              </>
            )}
          </div>

          {/* The one tracking entry point on this page */}
          <div id="track" className="mx-auto mt-10 max-w-xl scroll-mt-24 text-left">
            <form
              onSubmit={startTracking}
              className="flex gap-2 rounded-2xl border border-slate-200 bg-white p-2 shadow-pop"
            >
              <label htmlFor="landing-tracking" className="sr-only">
                Tracking ID
              </label>
              <div className="relative flex-1">
                <Search
                  className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400"
                  aria-hidden
                />
                <input
                  id="landing-tracking"
                  value={trackingCode}
                  onChange={(event) => setTrackingCode(event.target.value)}
                  placeholder="Enter tracking ID — e.g. CC-XXXXXXXX"
                  className="w-full bg-transparent py-2.5 pl-9 pr-3 font-mono text-sm text-navy-950 placeholder:font-sans placeholder:text-slate-400 focus:outline-none"
                />
              </div>
              <Button type="submit">Track</Button>
            </form>
            <p className="mt-2 text-center text-xs text-slate-500">
              Tracking is private — you&apos;ll sign in to see your parcels.
            </p>
          </div>
        </div>
      </section>

      {/* ---------- Trust strip ---------- */}
      <section className="mx-auto max-w-6xl px-4 py-10 sm:px-6">
        <div className="grid gap-4 sm:grid-cols-3">
          {[
            { icon: Calculator, title: 'Upfront pricing', detail: 'Handling + weight + distance, quoted before you commit. Express adds 25%.' },
            { icon: PackageCheck, title: 'Full audit trail', detail: 'Every status change is timestamped and kept with the parcel forever.' },
            { icon: ShieldCheck, title: 'Verified riders', detail: 'Provisioned rider logins, one active parcel at a time, role-checked APIs.' },
          ].map((item) => (
            <div key={item.title} className="flex items-start gap-3 rounded-card border border-slate-200 bg-white p-5">
              <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-navy-800 text-white">
                <item.icon className="h-5 w-5" aria-hidden />
              </span>
              <span>
                <span className="block text-sm font-semibold text-navy-950">{item.title}</span>
                <span className="mt-0.5 block text-sm text-slate-600">{item.detail}</span>
              </span>
            </div>
          ))}
        </div>
      </section>

      {/* ---------- How it works: numbered timeline ---------- */}
      <section id="how-it-works" className="border-y border-slate-100 bg-canvas">
        <div className="mx-auto max-w-6xl px-4 py-14 sm:px-6">
          <p className="text-xs font-semibold uppercase tracking-[0.16em] text-navy-700">How it works</p>
          <h2 className="mt-2 text-2xl font-bold tracking-tight text-navy-950">
            Three steps, zero phone calls
          </h2>
          <ol className="mt-8 grid gap-8 md:grid-cols-3 md:gap-6">
            {STEPS.map((step, index) => (
              <li key={step.number} className="relative">
                {index < STEPS.length - 1 ? (
                  <span aria-hidden className="absolute left-12 top-6 hidden h-px w-[calc(100%-3rem)] bg-navy-200 md:block" />
                ) : null}
                <span className="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-navy-800 font-mono text-sm font-bold text-white">
                  {step.number}
                </span>
                <step.icon className="mt-4 h-6 w-6 text-navy-700" aria-hidden />
                <h3 className="mt-2 font-semibold text-navy-950">{step.title}</h3>
                <p className="mt-1 max-w-xs text-sm text-slate-600">{step.detail}</p>
              </li>
            ))}
          </ol>
        </div>
      </section>

      {/* ---------- Real pricing, not marketing copy ---------- */}
      <section id="pricing" className="mx-auto max-w-6xl scroll-mt-16 px-4 py-14 sm:px-6">
        <p className="text-xs font-semibold uppercase tracking-[0.16em] text-navy-700">Transparent pricing</p>
        <div className="mt-2 flex flex-wrap items-end justify-between gap-3">
          <h2 className="max-w-xl text-2xl font-bold tracking-tight text-navy-950">
            Know the exact fee before you send
          </h2>
          <Link to={paths.register} className="text-sm font-medium text-accent-700 hover:underline">
            Sign up to get exact quotes →
          </Link>
        </div>
        <div className="mt-6 grid gap-4 md:grid-cols-3">
          {RATES.map((rate) => (
            <div key={rate.name} className="rounded-card border border-slate-200 bg-white p-6">
              <div className="flex items-baseline justify-between">
                <h3 className="font-semibold text-navy-950">{rate.name}</h3>
                <p className="text-2xl font-bold tracking-tight text-navy-800">{rate.fee}</p>
              </div>
              <p className="mt-1 text-sm text-slate-600">{rate.detail}</p>
              <p className="mt-3 inline-block rounded-full bg-navy-50 px-2.5 py-0.5 text-xs font-medium text-navy-800">
                {rate.example}
              </p>
            </div>
          ))}
        </div>
        <div className="mt-4 rounded-card border border-slate-200 bg-white p-5 text-sm text-slate-600">
          <p>
            <span className="font-semibold text-navy-900">On top of handling:</span>{' '}
            ₦200 per kilogram + ₦100 per kilometre. Express delivery adds 25%
            of the base cost. Logged-in customers get an itemized quote for
            every parcel before committing.
          </p>
        </div>
      </section>

      {/* ---------- Final CTA ---------- */}
      <section className="mx-auto max-w-6xl px-4 pb-14 sm:px-6">
        <div className="flex flex-col items-start justify-between gap-4 rounded-2xl bg-navy-900 p-8 text-white sm:flex-row sm:items-center sm:p-10">
          <div>
            <h2 className="text-2xl font-bold tracking-tight">Ready to send your first parcel?</h2>
            <p className="mt-1 text-navy-100">Free customer account. Tracking code in under a minute.</p>
          </div>
          <Button
            variant="secondary"
            className="border-0"
            onClick={() => navigate(user ? homeFor(user.role) : paths.register)}
          >
            {user ? 'Open dashboard' : 'Create account'}
            <ArrowRight className="h-4 w-4" aria-hidden />
          </Button>
        </div>
        <p className="mt-6 flex items-center gap-2 text-sm text-slate-500">
          <MapPin className="h-4 w-4" aria-hidden />
          Serving halls, faculties, the library and campus gates — 08:00–18:00, Mon–Sat.
        </p>
      </section>

      <Footer />
    </div>
  );
}
