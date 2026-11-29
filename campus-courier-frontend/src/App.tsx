import { Navigate, Route, Routes, useNavigate } from 'react-router-dom';
import {
  Bike,
  CalendarClock,
  Home,
  LayoutDashboard,
  Package,
  Plus,
  Calculator,
  Radar,
  UserCheck,
  UserRound,
} from 'lucide-react';
import { RequireRole, homeFor } from './routes/guards';
import { useAuth } from './contexts/AuthContext';
import { paths } from './routes/paths';
import { AppShell } from './components/layout/AppShell';
import { Footer, Navbar } from './components/layout/Navbar';
import { ToastViewport } from './components/common/Toast';
import { LandingPage } from './pages/public/LandingPage';
import { NotFoundPage } from './pages/public/NotFoundPage';
import { LoginPage } from './pages/auth/LoginPage';
import { RegisterPage } from './pages/auth/RegisterPage';
import { CustomerDashboardPage } from './pages/customer/CustomerDashboardPage';
import { CreateParcelPage } from './pages/customer/CreateParcelPage';
import { PricingPage } from './pages/customer/PricingPage';
import { TrackParcelPage } from './pages/customer/TrackParcelPage';
import { ParcelHistoryPage } from './pages/customer/ParcelHistoryPage';
import { CustomerParcelPage } from './pages/customer/CustomerParcelPage';
import { AdminDashboardPage } from './pages/admin/AdminDashboardPage';
import { ManageParcelsPage } from './pages/admin/ManageParcelsPage';
import { AdminParcelPage } from './pages/admin/AdminParcelPage';
import { ManageRidersPage } from './pages/admin/ManageRidersPage';
import { AssignRiderPage } from './pages/admin/AssignRiderPage';
import { DeliveryManagementPage } from './pages/admin/DeliveryManagementPage';
import { RiderDashboardPage } from './pages/rider/RiderDashboardPage';
import { RiderParcelsPage } from './pages/rider/RiderParcelsPage';
import { RiderProfilePage } from './pages/rider/RiderProfilePage';

function PublicLayout() {
  return (
    <>
      <Navbar />
      <LandingPage />
      <Footer />
    </>
  );
}

/** After login, land on the role-appropriate dashboard. */
function RoleHome() {
  const { user, isLoading } = useAuth();
  if (isLoading) return null;
  if (!user) return <Navigate to={paths.login} replace />;
  return <Navigate to={homeFor(user.role)} replace />;
}

export default function App() {
  const navigate = useNavigate();
  return (
    <>
      <Routes>
        {/* Public */}
        <Route path={paths.home} element={<PublicLayout />} />
        <Route path={paths.login} element={<LoginPage />} />
        <Route path={paths.register} element={<RegisterPage />} />

        {/* Customer */}
        <Route element={<RequireRole roles={['CUSTOMER']} />}>
          <Route
            element={
              <AppShell
                title="Customer dashboard"
                eyebrow="Customer"
                search={{
                  placeholder: 'Track by code — e.g. CC-XXXXXXXX',
                  onSearch: (code) =>
                    navigate(paths.customer.track + `?code=${encodeURIComponent(code)}`),
                }}
                nav={[
                  { to: paths.customer.root, label: 'Dashboard', icon: Home },
                  { to: paths.customer.create, label: 'New parcel', icon: Plus },
                  { to: paths.customer.pricing, label: 'Pricing', icon: Calculator },
                  { to: paths.customer.track, label: 'Track', icon: Radar },
                  { to: paths.customer.history, label: 'History', icon: CalendarClock },
                ]}
              />
            }
          >
            <Route path={paths.customer.root} element={<CustomerDashboardPage />} />
            <Route path={paths.customer.create} element={<CreateParcelPage />} />
            <Route path={paths.customer.pricing} element={<PricingPage />} />
            <Route path={paths.customer.track} element={<TrackParcelPage />} />
            <Route path={paths.customer.history} element={<ParcelHistoryPage />} />
            <Route path="/customer/parcels/:id" element={<CustomerParcelPage />} />
          </Route>
        </Route>

        {/* Admin */}
        <Route element={<RequireRole roles={['ADMIN']} />}>
          <Route
            element={
              <AppShell
                title="Operations overview"
                eyebrow="Admin"
                nav={[
                  { to: paths.admin.root, label: 'Dashboard', icon: LayoutDashboard },
                  { to: paths.admin.parcels, label: 'Parcels', icon: Package },
                  { to: paths.admin.assign, label: 'Assign rider', icon: UserCheck },
                  { to: paths.admin.riders, label: 'Riders', icon: Bike },
                  { to: paths.admin.deliveries, label: 'Deliveries', icon: CalendarClock },
                ]}
              />
            }
          >
            <Route path={paths.admin.root} element={<AdminDashboardPage />} />
            <Route path={paths.admin.parcels} element={<ManageParcelsPage />} />
            <Route path="/admin/parcels/:id" element={<AdminParcelPage />} />
            <Route path={paths.admin.riders} element={<ManageRidersPage />} />
            <Route path={paths.admin.assign} element={<AssignRiderPage />} />
            <Route path={paths.admin.deliveries} element={<DeliveryManagementPage />} />
          </Route>
        </Route>

        {/* Rider */}
        <Route element={<RequireRole roles={['RIDER']} />}>
          <Route
            element={
              <AppShell
                title="Rider workspace"
                eyebrow="Rider"
                nav={[
                  { to: paths.rider.root, label: 'Dashboard', icon: Home },
                  { to: paths.rider.parcels, label: 'My parcels', icon: Package },
                  { to: paths.rider.profile, label: 'Profile', icon: UserRound },
                ]}
              />
            }
          >
            <Route path={paths.rider.root} element={<RiderDashboardPage />} />
            <Route path={paths.rider.parcels} element={<RiderParcelsPage />} />
            <Route path={paths.rider.profile} element={<RiderProfilePage />} />
          </Route>
        </Route>

        <Route path="/home" element={<RoleHome />} />
        <Route path="*" element={<NotFoundPage />} />
      </Routes>
      <ToastViewport />
    </>
  );
}
