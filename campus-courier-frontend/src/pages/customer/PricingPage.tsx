import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { pricingSchema, type PricingFormInput, type PricingFormValues } from '../../schemas';
import { useCalculatePricing, usePricingRates } from '../../hooks/usePricing';
import { useParcels } from '../../hooks/useParcels';
import { useToast } from '../../contexts/ToastContext';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { Field, Input, Select, Checkbox } from '../../components/common/Field';
import { Button } from '../../components/common/Button';
import { EmptyState, ErrorState, Spinner } from '../../components/common/States';
import { apiErrorMessage, formatNaira } from '../../utils/format';

/**
 * Delivery pricing: pick one of your parcels, enter the distance,
 * optionally express — the backend returns the itemized quote.
 */
export function PricingPage() {
  const { notify } = useToast();
  const parcels = useParcels();
  const rates = usePricingRates();
  const quote = useCalculatePricing();

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<PricingFormInput, unknown, PricingFormValues>({
    resolver: zodResolver(pricingSchema),
    defaultValues: { express: false },
  });

  const onSubmit = async (values: PricingFormValues) => {
    try {
      await quote.mutateAsync({
        parcelId: values.parcelId,
        distanceInKm: values.distanceInKm,
        express: values.express,
      });
    } catch (error) {
      notify({
        kind: 'error',
        title: 'Quote failed',
        detail: apiErrorMessage(error, 'Please check the inputs and try again.'),
      });
    }
  };

  return (
    <div>
      <PageHeader
        title="Delivery pricing"
        subtitle="Transparent quotes: handling + weight + distance, with an optional 25% express surcharge."
      />
      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardTitle>Get a quote</CardTitle>
          <form onSubmit={handleSubmit(onSubmit)} className="grid gap-4" noValidate>
            <Field label="Parcel" error={errors.parcelId?.message}>
              <Select invalid={Boolean(errors.parcelId)} {...register('parcelId')} defaultValue="">
                <option value="" disabled>
                  {parcels.isLoading ? 'Loading parcels…' : 'Choose one of your parcels'}
                </option>
                {(parcels.data ?? []).map((parcel) => (
                  <option key={parcel.id} value={parcel.id}>
                    {parcel.trackingId} · {parcel.parcelType} · {parcel.weight} kg
                  </option>
                ))}
              </Select>
            </Field>
            <Field
              label="Distance (km)"
              error={errors.distanceInKm?.message}
              hint="Delivery distance in kilometres."
            >
              <Input
                invalid={Boolean(errors.distanceInKm)}
                type="number"
                step="0.1"
                min="0"
                placeholder="e.g. 8"
                {...register('distanceInKm')}
              />
            </Field>
            <Checkbox label="Express delivery (+25%)" {...register('express')} />
            <div>
              <Button type="submit" disabled={quote.isPending}>
                {quote.isPending ? 'Calculating…' : 'Calculate price'}
              </Button>
            </div>
          </form>
          <div className="mt-4 rounded-input bg-slate-50 p-3 text-xs text-slate-500">
            Current rates:{' '}
            {rates.data
              ? `₦${rates.data.weightRatePerKg}/kg · ₦${rates.data.distanceRatePerKm}/km · ${rates.data.expressSurchargePercentage}% express`
              : 'loading…'}
          </div>
        </Card>

        <Card>
          <CardTitle>Quote</CardTitle>
          {quote.isPending ? (
            <Spinner label="Calculating…" />
          ) : quote.isError ? (
            <ErrorState
              title="Could not calculate"
              detail={apiErrorMessage(quote.error, 'Please try again.')}
              onRetry={() => quote.reset()}
            />
          ) : !quote.data ? (
            <EmptyState
              title="No quote yet"
              detail="Choose a parcel, enter the distance and calculate — the itemized breakdown appears here."
            />
          ) : (
            <dl className="space-y-2 text-sm">
              <Row label="Handling fee" value={formatNaira(quote.data.handlingFee)} />
              <Row label={`Weight (${quote.data.weight} kg)`} value={formatNaira(quote.data.weightCharge)} />
              <Row label={`Distance (${quote.data.distanceInKm} km)`} value={formatNaira(quote.data.distanceCharge)} />
              <Row label="Express surcharge" value={formatNaira(quote.data.expressSurcharge)} />
              <div className="!mt-4 border-t border-slate-200 pt-3">
                <Row label="Total" value={formatNaira(quote.data.totalFee)} strong />
              </div>
              <p className="pt-1 text-xs text-slate-400">Currency: {quote.data.currency}</p>
            </dl>
          )}
        </Card>
      </div>
    </div>
  );
}

function Row({ label, value, strong = false }: { label: string; value: string; strong?: boolean }) {
  return (
    <div className="flex items-center justify-between">
      <dt className="text-slate-500">{label}</dt>
      <dd className={strong ? 'text-base font-bold text-navy-950' : 'font-medium text-navy-900'}>
        {value}
      </dd>
    </div>
  );
}
