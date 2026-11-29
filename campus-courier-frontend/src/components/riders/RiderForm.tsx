import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { riderProfileSchema, type RiderProfileFormValues } from '../../schemas';
import { Field, Input } from '../common/Field';
import { Button } from '../common/Button';

/** Rider profile form (admin create/edit). Login credentials are separate. */
export function RiderForm({
  defaultValues,
  onSubmit,
  submitting,
  submitLabel,
}: {
  defaultValues?: Partial<RiderProfileFormValues>;
  onSubmit: (values: RiderProfileFormValues) => void;
  submitting: boolean;
  submitLabel: string;
}) {
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<RiderProfileFormValues>({
    resolver: zodResolver(riderProfileSchema),
    defaultValues,
  });

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="grid gap-4 sm:grid-cols-2" noValidate>
      <Field label="Full name" error={errors.fullName?.message}>
        <Input
          invalid={Boolean(errors.fullName)}
          placeholder="e.g. Yaw Mensah"
          autoComplete="name"
          {...register('fullName')}
        />
      </Field>
      <Field label="Phone number" error={errors.phoneNumber?.message}>
        <Input
          invalid={Boolean(errors.phoneNumber)}
          placeholder="e.g. 0244123456"
          autoComplete="tel"
          {...register('phoneNumber')}
        />
      </Field>
      <div className="sm:col-span-2">
        <Button type="submit" disabled={submitting} className="w-full sm:w-auto">
          {submitting ? 'Working…' : submitLabel}
        </Button>
      </div>
    </form>
  );
}
