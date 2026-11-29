import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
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
    icon: ClipboardCheck,
    title: '1. Register your parcel',
    detail: 'Enter sender, recipient, locations and weight. Get a CC-XXXXXXXX tracking code instantly.',
  },
  {
    icon: Bike,
    title: '2. We dispatch a rider',
    detail: 'An available campus rider is assigned and your parcel moves PENDING → ASSIGNED.',
  },
  {
    icon: Route,
    title: '3. Follow every step',
    detail: 'Watch PICKED_UP → IN_TRANSIT → DELIVERED with timestamps on the tracking page.',
  },
];

const PARCEL_TYPES = [
  { name: 'Documents', fee: '₦500', detail: 'Letters, forms and certificates at the cheapest handling rate.' },
  { name: 'Fragile', fee: '₦1,500', detail: 'Glass and electronics with careful-handling packaging.' },
  { name: 'Bulk freight', fee: '₦3,000', detail: 'Move-out boxes and department equipment, vehicle included.' },
];

/**
 * Public landing page. The tracking box needs a login first: the backend
 * exposes tracking only to authenticated owners (no public endpoint),
 * so guests are routed to sign-in — never to private data.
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
      {/* Hero */}
      <section className="border-b border-slate-100 bg-gradient-to-b from-navy-50 to-white">
        <div className="mx-auto grid max-w-6xl gap-10 px-4 py-14 sm:px-6 lg:grid-cols-2 lg:items-center lg:py-20">
          <div>
            <p className="inline-flex items-center gap-2 rounded-full bg-navy-800 px-3 py-1 text-xs font-medium text-white">
              <Package className="h-3.5 w-3.5" aria-hidden />
              Campus delivery, tracked end-to-end
            </p>
            <h1 className="mt-4 text-4xl font-bold tracking-tight text-navy-950 sm:text-5xl">
              Send it across campus. Track every step.
            </h1>
            <p className="mt-4 max-w-lg text-lg text-slate-600">
              Documents, fragile items and bulk freight — registered in
              seconds, dispatched to verified riders, and tracked from
              pickup to handover.
            </p>
            <div className="mt-6 flex flex-wrap gap-3">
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
          </div>
          {/* Tracking card */}
          <div id="track" className="rounded-card border border-slate-200 bg-white p-6 shadow-pop">
            <h2 className="flex items-center gap-2 text-base font-semibold text-navy-900">
              <Search className="h-5 w-5 text-navy-700" aria-hidden />
              Track your parcel
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              Enter the CC-XXXXXXXX code from your receipt. Tracking is
              private — you&apos;ll sign in first.
            </p>
            <form onSubmit={startTracking} className="mt-4 flex gap-2">
              <label htmlFor="tracking-code" className="sr-only">
                Tracking ID
              </label>
              <input
                id="tracking-code"
                value={trackingCode}
                onChange={(event) => setTrackingCode(event.target.value)}
                placeholder="CC-XXXXXXXX"
                className="w-full rounded-input border border-slate-200 bg-white px-3 py-2 font-mono text-sm shadow-sm placeholder:text-slate-400 focus:outline-2 focus:outline-accent-500"
              />
              <Button type="submit">Track</Button>
            </form>
          </div>
        </div>
      </section>

      {/* How it works */}
      <section id="how-it-works" className="mx-auto max-w-6xl px-4 py-14 sm:px-6">
        <h2 className="text-2xl font-bold tracking-tight text-navy-950">How it works</h2>
        <div className="mt-6 grid gap-4 md:grid-cols-3">
          {STEPS.map((step) => (
            <div key={step.title} className="rounded-card border border-slate-200 bg-white p-6 shadow-card">
              <step.icon className="h-7 w-7 text-navy-700" aria-hidden />
              <h3 className="mt-3 font-semibold text-navy-950">{step.title}</h3>
              <p className="mt-1 text-sm text-slate-600">{step.detail}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Services */}
      <section id="services" className="border-y border-slate-100 bg-canvas">
        <div className="mx-auto max-w-6xl px-4 py-14 sm:px-6">
          <h2 className="text-2xl font-bold tracking-tight text-navy-950">Services &amp; handling</h2>
          <p className="mt-2 max-w-2xl text-slate-600">
            Transparent flat handling fees per parcel type, plus a small
            weight and distance charge you can preview before sending.
          </p>
          <div className="mt-6 grid gap-4 md:grid-cols-3">
            {PARCEL_TYPES.map((service) => (
              <div key={service.name} className="rounded-card border border-slate-200 bg-white p-6 shadow-card">
                <div className="flex items-baseline justify-between">
                  <h3 className="font-semibold text-navy-950">{service.name}</h3>
                  <p className="text-lg font-bold text-navy-800">{service.fee}</p>
                </div>
                <p className="mt-1 text-sm text-slate-600">{service.detail}</p>
              </div>
            ))}
          </div>
          <div className="mt-6 grid gap-4 text-sm text-slate-600 md:grid-cols-3">
            <p className="flex items-start gap-2"><Calculator className="mt-0.5 h-4 w-4 shrink-0 text-navy-700" aria-hidden /> Instant price quotes with express option.</p>
            <p className="flex items-start gap-2"><PackageCheck className="mt-0.5 h-4 w-4 shrink-0 text-navy-700" aria-hidden /> Status history with timestamps for every parcel.</p>
            <p className="flex items-start gap-2"><ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-navy-700" aria-hidden /> Verified riders, role-based access, private tracking.</p>
          </div>
        </div>
      </section>

      {/* CTA */}
      <section className="mx-auto max-w-6xl px-4 py-14 sm:px-6">
        <div className="flex flex-col items-start justify-between gap-4 rounded-card bg-navy-800 p-8 text-white sm:flex-row sm:items-center">
          <div>
            <h2 className="text-2xl font-bold">Ready to send your first parcel?</h2>
            <p className="mt-1 text-navy-100">Free customer account. Tracking code in under a minute.</p>
          </div>
          <Button
            variant="secondary"
            onClick={() => navigate(user ? homeFor(user.role) : paths.register)}
            className="border-0"
          >
            {user ? 'Open dashboard' : 'Create account'}
            <ArrowRight className="h-4 w-4" aria-hidden />
          </Button>
        </div>
        <p className="mt-8 flex items-center gap-2 text-sm text-slate-500">
          <MapPin className="h-4 w-4" aria-hidden />
          Serving halls, faculties, the library and campus gates —0800–1800, Mon–Sat.
        </p>
      </section>
      <Footer />
    </div>
  );
}
