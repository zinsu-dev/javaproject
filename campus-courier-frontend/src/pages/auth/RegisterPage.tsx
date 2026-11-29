import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { registerSchema, type RegisterFormValues } from '../../schemas';
import { useAuth } from '../../contexts/AuthContext';
import { useToast } from '../../contexts/ToastContext';
import { homeFor } from '../../routes/guards';
import { paths } from '../../routes/paths';
import { apiErrorMessage } from '../../utils/format';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { Field, Input } from '../../components/common/Field';
import { Package } from 'lucide-react';

export function RegisterPage() {
  const { user, register } = useAuth();
  const { notify } = useToast();
  const navigate = useNavigate();

  const {
    register: field,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterFormValues>({ resolver: zodResolver(registerSchema) });

  if (user) return <Navigate to={homeFor(user.role)} replace />;

  const onSubmit = async (values: RegisterFormValues) => {
    try {
      await register(values.fullName, values.email, values.password);
      notify({ kind: 'success', title: 'Account created', detail: 'Welcome to Campus Courier.' });
      navigate(paths.customer.root);
    } catch (error) {
      notify({
        kind: 'error',
        title: 'Registration failed',
        detail: apiErrorMessage(error, 'Please try again.'),
      });
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-canvas px-4 py-10">
      <div className="w-full max-w-md">
        <Link to={paths.home} className="mb-6 flex items-center justify-center gap-2">
          <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-navy-800 text-white">
            <Package className="h-5 w-5" aria-hidden />
          </span>
          <span className="text-lg font-bold text-navy-950">Campus Courier</span>
        </Link>
        <Card>
          <h1 className="text-xl font-bold text-navy-950">Create your account</h1>
          <p className="mb-5 mt-1 text-sm text-slate-500">
            Free customer account — register parcels and track them live.
          </p>
          <form onSubmit={handleSubmit(onSubmit)} className="grid gap-4" noValidate>
            <Field label="Full name" error={errors.fullName?.message}>
              <Input
                invalid={Boolean(errors.fullName)}
                autoComplete="name"
                placeholder="e.g. Ama Serwaa"
                {...field('fullName')}
              />
            </Field>
            <Field label="Email" error={errors.email?.message}>
              <Input
                invalid={Boolean(errors.email)}
                type="email"
                autoComplete="email"
                placeholder="you@example.com"
                {...field('email')}
              />
            </Field>
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="Password" error={errors.password?.message}>
                <Input
                  invalid={Boolean(errors.password)}
                  type="password"
                  autoComplete="new-password"
                  placeholder="Min. 8 characters"
                  {...field('password')}
                />
              </Field>
              <Field label="Confirm password" error={errors.confirmPassword?.message}>
                <Input
                  invalid={Boolean(errors.confirmPassword)}
                  type="password"
                  autoComplete="new-password"
                  placeholder="Repeat password"
                  {...field('confirmPassword')}
                />
              </Field>
            </div>
            <Button type="submit" disabled={isSubmitting}>
              {isSubmitting ? 'Creating account…' : 'Create account'}
            </Button>
          </form>
          <p className="mt-4 text-center text-sm text-slate-500">
            Already have an account?{' '}
            <Link to={paths.login} className="font-medium text-accent-700 hover:underline">
              Log in
            </Link>
          </p>
        </Card>
      </div>
    </div>
  );
}
