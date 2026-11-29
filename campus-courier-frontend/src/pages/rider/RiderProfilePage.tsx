import { useAuth } from '../../contexts/AuthContext';
import { useMyRiderProfile } from '../../hooks/useRiders';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { ErrorState, Spinner } from '../../components/common/States';
import { AvailabilityBadge, RoleBadge } from '../../components/common/Badge';

/** The rider's own login + linked dispatch profile. */
export function RiderProfilePage() {
  const { user } = useAuth();
  const profile = useMyRiderProfile();

  return (
    <div className="max-w-2xl">
      <PageHeader title="My profile" subtitle="Your login and linked dispatch profile." />
      <div className="grid gap-4">
        <Card>
          <CardTitle>Login account</CardTitle>
          <dl className="space-y-2 text-sm">
            <Row label="Name" value={user?.fullName ?? '—'} />
            <Row label="Email" value={user?.email ?? '—'} />
            <Row label="Role">
              {user ? <RoleBadge role={user.role} /> : null}
            </Row>
          </dl>
        </Card>
        <Card>
          <CardTitle>Dispatch profile</CardTitle>
          {profile.isLoading ? (
            <Spinner label="Loading profile…" />
          ) : profile.isError || !profile.data ? (
            <ErrorState
              title="No profile linked"
              detail="Ask an administrator to link your login to a dispatch profile."
              onRetry={() => profile.refetch()}
            />
          ) : (
            <dl className="space-y-2 text-sm">
              <Row label="Name" value={profile.data.fullName} />
              <Row label="Phone" value={profile.data.phoneNumber} />
              <Row label="Availability">
                <AvailabilityBadge available={profile.data.available} />
              </Row>
            </dl>
          )}
        </Card>
      </div>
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
