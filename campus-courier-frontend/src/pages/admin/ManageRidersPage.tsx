import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link } from 'react-router-dom';
import { Plus } from 'lucide-react';
import { riderAccountSchema, riderProfileSchema, type RiderAccountFormValues, type RiderProfileFormValues } from '../../schemas';
import {
  useAdminUsers,
  useCreateRiderAccount,
  useDeleteRider,
  useRiderParcels,
  useRiders,
  useUpdateRider,
} from '../../hooks/useRiders';
import { useToast } from '../../contexts/ToastContext';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { EmptyState, ErrorState, SkeletonRows, Spinner } from '../../components/common/States';
import { AvailabilityBadge, StatusBadge } from '../../components/common/Badge';
import { Table } from '../../components/common/Table';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { Field, Input } from '../../components/common/Field';
import { Button } from '../../components/common/Button';
import { Modal } from '../../components/common/Modal';
import { paths } from '../../routes/paths';
import { apiErrorMessage } from '../../utils/format';
import type { RiderResponse } from '../../types';

/**
 * Rider management: profiles table, provision-login form, edit form,
 * per-rider parcel view, admin user list. Dialogs keep everything on
 * one screen without dead-end navigation.
 */
export function ManageRidersPage() {
  const { notify } = useToast();
  const riders = useRiders();
  const [showCreate, setShowCreate] = useState(false);
  const [editing, setEditing] = useState<RiderResponse | null>(null);
  const [viewing, setViewing] = useState<RiderResponse | null>(null);
  const [pendingDelete, setPendingDelete] = useState<RiderResponse | null>(null);
  const remove = useDeleteRider();

  const confirmDelete = async () => {
    if (!pendingDelete) return;
    try {
      await remove.mutateAsync(pendingDelete.id);
      notify({ kind: 'success', title: 'Rider deleted' });
      setPendingDelete(null);
    } catch (error) {
      notify({
        kind: 'error',
        title: 'Delete failed',
        detail: apiErrorMessage(error, 'Riders with active parcels or history cannot be deleted.'),
      });
    }
  };

  return (
    <div>
      <PageHeader
        title="Manage riders"
        subtitle="Dispatch profiles, logins, availability and parcel links."
        action={
          <Button onClick={() => setShowCreate(true)}>
            <Plus className="h-4 w-4" aria-hidden /> Provision rider login
          </Button>
        }
      />
      <Card>
        <CardTitle>Rider profiles</CardTitle>
        {riders.isLoading ? (
          <SkeletonRows />
        ) : riders.isError ? (
          <ErrorState detail="We could not load riders." onRetry={() => riders.refetch()} />
        ) : (
          <Table<RiderResponse>
            rows={riders.data ?? []}
            empty={
              <EmptyState
                title="No riders yet"
                detail="Provision the first rider login — a dispatch profile is created and linked automatically."
              />
            }
            columns={[
              {
                header: 'Name',
                render: (row) => (
                  <button
                    type="button"
                    onClick={() => setViewing(row)}
                    className="font-medium text-navy-900 hover:underline"
                  >
                    {row.fullName}
                  </button>
                ),
              },
              { header: 'Phone', render: (row) => <span className="text-slate-600">{row.phoneNumber}</span> },
              { header: 'Status', render: (row) => <AvailabilityBadge available={row.available} /> },
              {
                header: 'Actions',
                render: (row) => (
                  <span className="flex gap-3">
                    <button type="button" onClick={() => setViewing(row)} className="font-medium text-accent-700 hover:underline">
                      Parcels
                    </button>
                    <button type="button" onClick={() => setEditing(row)} className="font-medium text-accent-700 hover:underline">
                      Edit
                    </button>
                    <button type="button" onClick={() => setPendingDelete(row)} className="font-medium text-rose-600 hover:underline">
                      Delete
                    </button>
                  </span>
                ),
              },
            ]}
          />
        )}
      </Card>

      <Modal open={showCreate} title="Provision rider login" onClose={() => setShowCreate(false)}>
        <CreateRiderAccountForm
          onDone={() => {
            setShowCreate(false);
            notify({ kind: 'success', title: 'Rider provisioned', detail: 'Login created and profile linked.' });
          }}
        />
      </Modal>

      <Modal open={editing !== null} title="Edit rider profile" onClose={() => setEditing(null)}>
        {editing ? (
          <EditRiderForm
            rider={editing}
            onDone={() => {
              setEditing(null);
              notify({ kind: 'success', title: 'Rider updated' });
            }}
          />
        ) : null}
      </Modal>

      <Modal open={viewing !== null} title={viewing ? `${viewing.fullName} — parcels` : ''} onClose={() => setViewing(null)} wide>
        {viewing ? <RiderParcels riderId={viewing.id} /> : null}
      </Modal>

      <ConfirmDialog
        open={pendingDelete !== null}
        title="Delete this rider?"
        body={`${pendingDelete?.fullName ?? ''} can only be deleted with no active parcels and no protected history.`}
        confirmLabel="Delete rider"
        busy={remove.isPending}
        onConfirm={confirmDelete}
        onCancel={() => setPendingDelete(null)}
      />

      <AdminUsersCard />
    </div>
  );
}

function CreateRiderAccountForm({ onDone }: { onDone: () => void }) {
  const { notify } = useToast();
  const create = useCreateRiderAccount();
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<RiderAccountFormValues>({ resolver: zodResolver(riderAccountSchema) });

  const onSubmit = async (values: RiderAccountFormValues) => {
    try {
      await create.mutateAsync(values);
      onDone();
    } catch (error) {
      notify({
        kind: 'error',
        title: 'Provisioning failed',
        detail: apiErrorMessage(error, 'Please check the form.'),
      });
    }
  };

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="grid gap-4 sm:grid-cols-2" noValidate>
      <Field label="Full name" error={errors.fullName?.message}>
        <Input invalid={Boolean(errors.fullName)} {...register('fullName')} />
      </Field>
      <Field label="Phone number" error={errors.phoneNumber?.message}>
        <Input invalid={Boolean(errors.phoneNumber)} {...register('phoneNumber')} />
      </Field>
      <Field label="Login email" error={errors.email?.message}>
        <Input invalid={Boolean(errors.email)} type="email" {...register('email')} />
      </Field>
      <Field label="Login password" error={errors.password?.message}>
        <Input invalid={Boolean(errors.password)} type="password" autoComplete="new-password" {...register('password')} />
      </Field>
      <p className="text-xs text-slate-500 sm:col-span-2">
        Creates a RIDER login AND links a new dispatch profile. Use “Edit” afterwards for name/phone changes.
      </p>
      <div className="sm:col-span-2">
        <Button type="submit" disabled={create.isPending}>
          {create.isPending ? 'Working…' : 'Create rider login'}
        </Button>
      </div>
    </form>
  );
}

function EditRiderForm({ rider, onDone }: { rider: RiderResponse; onDone: () => void }) {
  const { notify } = useToast();
  const update = useUpdateRider(rider.id);
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<RiderProfileFormValues>({
    resolver: zodResolver(riderProfileSchema),
    defaultValues: { fullName: rider.fullName, phoneNumber: rider.phoneNumber },
  });

  const onSubmit = async (values: RiderProfileFormValues) => {
    try {
      await update.mutateAsync(values);
      onDone();
    } catch (error) {
      notify({ kind: 'error', title: 'Update failed', detail: apiErrorMessage(error, 'Please try again.') });
    }
  };

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="grid gap-4 sm:grid-cols-2" noValidate>
      <Field label="Full name" error={errors.fullName?.message}>
        <Input invalid={Boolean(errors.fullName)} {...register('fullName')} />
      </Field>
      <Field label="Phone number" error={errors.phoneNumber?.message}>
        <Input invalid={Boolean(errors.phoneNumber)} {...register('phoneNumber')} />
      </Field>
      <div className="sm:col-span-2">
        <Button type="submit" disabled={update.isPending}>
          {update.isPending ? 'Working…' : 'Save changes'}
        </Button>
      </div>
    </form>
  );
}

function RiderParcels({ riderId }: { riderId: string }) {
  const parcels = useRiderParcels(riderId);
  if (parcels.isLoading) return <Spinner label="Loading parcels…" />;
  if (parcels.isError || !parcels.data) {
    return <ErrorState detail="Could not load this rider's parcels." onRetry={() => parcels.refetch()} />;
  }
  if (parcels.data.length === 0) {
    return <EmptyState title="No parcels" detail="This rider has never been assigned a parcel." />;
  }
  return (
    <Table
      rows={parcels.data}
      empty={<EmptyState title="No parcels" />}
      columns={[
        {
          header: 'Tracking ID',
          render: (row) => (
            <Link to={paths.admin.parcel(row.id)} className="font-mono text-[13px] font-medium text-accent-700 hover:underline">
              {row.trackingId}
            </Link>
          ),
        },
        { header: 'Type', render: (row) => <span className="text-xs font-medium text-navy-800">{row.parcelType}</span> },
        { header: 'Status', render: (row) => <StatusBadge status={row.status} /> },
      ]}
    />
  );
}

function AdminUsersCard() {
  const users = useAdminUsers();
  if (users.isLoading || users.isError || !users.data) return null;
  return (
    <Card className="mt-4">
      <CardTitle>Login accounts</CardTitle>
      <ul className="divide-y divide-slate-100">
        {users.data.map((user) => (
          <li key={user.id} className="flex items-center justify-between gap-3 py-2 text-sm">
            <span className="font-medium text-navy-900">{user.fullName}</span>
            <span className="text-xs text-slate-500">
              {user.email} · {user.role}
            </span>
          </li>
        ))}
      </ul>
    </Card>
  );
}
