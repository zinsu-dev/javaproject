import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { loginSchema, type LoginFormValues } from '../../schemas';
import { useAuth } from '../../contexts/AuthContext';
import { useToast } from '../../contexts/ToastContext';
import { homeFor } from '../../routes/guards';
import { paths } from '../../routes/paths';
import { apiErrorMessage } from '../../utils/format';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { Field, Input } from '../../components/common/Field';
import { Package } from 'lucide-react';

export function LoginPage() {
  const { user, login } = useAuth();
  const { notify } = useToast();
  const navigate = useNavigate();
  const location = useLocation() as { state?: { from?: string; code?: string } };

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormValues>({ resolver: zodResolver(loginSchema) });

  if (user) return <Navigate to={homeFor(user.role)} replace />;

  const onSubmit = async (values: LoginFormValues) => {
    try {
      await login(values.email, values.password);
      const from = location.state?.from;
      if (from === paths.customer.track && location.state?.code) {
        navigate(`${from}?code=${encodeURIComponent(location.state.code)}`);
      } else {
        navigate(from ?? paths.home);
      }
    } catch (error) {
      notify({
        kind: 'error',
        title: 'Login failed',
        detail: apiErrorMessage(error, 'Please check your details and try again.'),
      });
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-canvas px-4">
      <div className="w-full max-w-md">
        <Link to={paths.home} className="mb-6 flex items-center justify-center gap-2">
          <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-navy-800 text-white">
            <Package className="h-5 w-5" aria-hidden />
          </span>
          <span className="text-lg font-bold text-navy-950">Campus Courier</span>
        </Link>
        <Card>
          <h1 className="text-xl font-bold text-navy-950">Welcome back</h1>
          <p className="mb-5 mt-1 text-sm text-slate-500">
            Log in to track parcels, dispatch and pricing.
          </p>
          <form onSubmit={handleSubmit(onSubmit)} className="grid gap-4" noValidate>
            <Field label="Email" error={errors.email?.message}>
              <Input
                invalid={Boolean(errors.email)}
                type="email"
                autoComplete="email"
                placeholder="you@example.com"
                {...register('email')}
              />
            </Field>
            <Field label="Password" error={errors.password?.message}>
              <Input
                invalid={Boolean(errors.password)}
                type="password"
                autoComplete="current-password"
                placeholder="••••••••"
                {...register('password')}
              />
            </Field>
            <Button type="submit" disabled={isSubmitting}>
              {isSubmitting ? 'Logging in…' : 'Log in'}
            </Button>
          </form>
          <p className="mt-4 text-center text-sm text-slate-500">
            New here?{' '}
            <Link to={paths.register} className="font-medium text-accent-700 hover:underline">
              Create an account
            </Link>
          </p>
        </Card>
      </div>
    </div>
  );
}
