import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { parcelSchema, type ParcelFormInput, type ParcelFormValues } from '../../schemas';
import type { ParcelType } from '../../types';
import { Field, Input, Select } from '../common/Field';
import { Button } from '../common/Button';

const PARCEL_TYPES: Array<{ value: ParcelType; label: string; hint: string }> = [
  { value: 'DOCUMENT', label: 'Document — ₦500 handling', hint: 'Letters, forms, certificates' },
  { value: 'FRAGILE', label: 'Fragile — ₦1,500 handling', hint: 'Glass, electronics, breakables' },
  { value: 'BULK', label: 'Bulk freight — ₦3,000 handling', hint: 'Boxes, equipment, heavy loads' },
];

/** Shared parcel form (create; admin edit reuses it with defaults). */
export function ParcelForm({
  defaultValues,
  onSubmit,
  submitting,
  submitLabel,
}: {
  defaultValues?: Partial<ParcelFormValues>;
  onSubmit: (values: ParcelFormValues) => void;
  submitting: boolean;
  submitLabel: string;
}) {
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ParcelFormInput, unknown, ParcelFormValues>({
    resolver: zodResolver(parcelSchema),
    defaultValues: { parcelType: 'DOCUMENT', ...defaultValues },
  });

  return (
    <form
      onSubmit={handleSubmit(onSubmit)}
      className="grid gap-4 sm:grid-cols-2"
      noValidate
    >
      <div className="sm:col-span-2">
        <Field label="Parcel type" error={errors.parcelType?.message}>
          <Select invalid={Boolean(errors.parcelType)} {...register('parcelType')}>
            {PARCEL_TYPES.map((type) => (
              <option key={type.value} value={type.value}>
                {type.label}
              </option>
            ))}
          </Select>
        </Field>
      </div>
      <Field label="Sender name" error={errors.senderName?.message}>
        <Input
          invalid={Boolean(errors.senderName)}
          placeholder="e.g. Ama Serwaa"
          autoComplete="name"
          {...register('senderName')}
        />
      </Field>
      <Field label="Recipient name" error={errors.recipientName?.message}>
        <Input
          invalid={Boolean(errors.recipientName)}
          placeholder="e.g. Kofi Mensah"
          autoComplete="name"
          {...register('recipientName')}
        />
      </Field>
      <Field label="Pickup location" error={errors.pickupLocation?.message}>
        <Input
          invalid={Boolean(errors.pickupLocation)}
          placeholder="e.g. Unity Hall, Room 12"
          {...register('pickupLocation')}
        />
      </Field>
      <Field label="Destination" error={errors.destination?.message}>
        <Input
          invalid={Boolean(errors.destination)}
          placeholder="e.g. Main Library desk"
          {...register('destination')}
        />
      </Field>
      <div className="sm:col-span-2">
        <Field
          label="Weight (kg)"
          error={errors.weight?.message}
          hint="Must be greater than zero. Used for the weight charge."
        >
          <Input
            invalid={Boolean(errors.weight)}
            type="number"
            step="0.001"
            min="0"
            placeholder="e.g. 2.5"
            {...register('weight')}
          />
        </Field>
      </div>
      <div className="sm:col-span-2">
        <Button type="submit" disabled={submitting} className="w-full sm:w-auto">
          {submitting ? 'Working…' : submitLabel}
        </Button>
      </div>
    </form>
  );
}
