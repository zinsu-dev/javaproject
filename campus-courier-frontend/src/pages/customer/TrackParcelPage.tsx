import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useSearchParams } from 'react-router-dom';
import { trackingSchema, type TrackingFormValues } from '../../schemas';
import { useTracking } from '../../hooks/useParcels';
import { useToast } from '../../contexts/ToastContext';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { Field, Input } from '../../components/common/Field';
import { Button } from '../../components/common/Button';
import { EmptyState, ErrorState, Spinner } from '../../components/common/States';
import { ParcelTypeBadge, StatusBadge } from '../../components/common/Badge';
import { StatusTimeline } from '../../components/tracking/StatusTimeline';
import { apiErrorMessage, formatNaira, formatWeight } from '../../utils/format';

/**
 * Customer tracking: enter a code → full detail + chronological history.
 * Only the requester's own parcels resolve (backend enforces ownership).
 */
export function TrackParcelPage() {
  const { notify } = useToast();
  const [searchParams] = useSearchParams();
  const [code, setCode] = useState<string | undefined>(
    () => searchParams.get('code') ?? undefined,
  );

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors },
  } = useForm<TrackingFormValues>({ resolver: zodResolver(trackingSchema) });

  useEffect(() => {
    const preset = searchParams.get('code');
    if (preset) {
      setValue('trackingId', preset);
      setCode(preset.toUpperCase());
    }
  }, [searchParams, setValue]);

  const tracking = useTracking(code);

  const onSubmit = (values: TrackingFormValues) => {
    setCode(values.trackingId.trim().toUpperCase());
  };

  useEffect(() => {
    if (tracking.isError) {
      notify({
        kind: 'error',
        title: 'Tracking failed',
        detail: apiErrorMessage(tracking.error, 'Parcel not found.'),
      });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tracking.isError]);

  const parcel = tracking.data?.parcel;

  return (
    <div>
      <PageHeader
        title="Track a parcel"
        subtitle="Live status, rider assignment and the complete event trail."
      />
      <Card className="max-w-xl">
        <form onSubmit={handleSubmit(onSubmit)} className="flex gap-2" noValidate>
          <div className="flex-1">
            <Field label="Tracking ID" error={errors.trackingId?.message}>
              <Input
                invalid={Boolean(errors.trackingId)}
                placeholder="CC-XXXXXXXX"
                className="font-mono uppercase"
                {...register('trackingId')}
              />
            </Field>
          </div>
          <div className="pt-[26px]">
            <Button type="submit">Track</Button>
          </div>
        </form>
      </Card>

      <div className="mt-4 grid gap-4 lg:grid-cols-5">
        <div className="lg:col-span-2">
          {tracking.isLoading || tracking.isFetching ? (
            <Spinner label="Looking up parcel…" />
          ) : tracking.isError ? (
            <ErrorState
              title="Parcel not found"
              detail="Check the code, or make sure you are signed in with the account that registered it."
              onRetry={() => tracking.refetch()}
            />
          ) : !tracking.data ? (
            <EmptyState
              title="Nothing tracked yet"
              detail="Enter a tracking ID above — or pick one from your parcel history."
            />
          ) : parcel ? (
            <Card>
              <CardTitle>Details</CardTitle>
              <dl className="space-y-2 text-sm">
                <Row label="Tracking ID">
                  <span className="font-mono">{parcel.trackingId}</span>
                </Row>
                <Row label="Type">
                  <ParcelTypeBadge type={parcel.parcelType} />
                </Row>
                <Row label="Status">
                  <StatusBadge status={parcel.status} />
                </Row>
                <Row
                  label="Route"
                  value={`${parcel.pickupLocation} → ${parcel.destination}`}
                />
                <Row label="Weight" value={formatWeight(parcel.weight)} />
                <Row label="Handling fee" value={formatNaira(parcel.handlingFee)} />
                <Row label="Rider">
                  {tracking.data.rider
                    ? `${tracking.data.rider.fullName} (${tracking.data.rider.phoneNumber})`
                    : 'Not assigned yet'}
                </Row>
              </dl>
            </Card>
          ) : null}
        </div>
        <div className="lg:col-span-3">
          {tracking.data ? (
            <Card>
              <CardTitle>Journey</CardTitle>
              <StatusTimeline history={tracking.data.history} />
            </Card>
          ) : null}
        </div>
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
