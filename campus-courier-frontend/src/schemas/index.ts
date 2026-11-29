import { z } from 'zod';

/** Shared shapes follow backend Bean Validation messages where possible. */

export const emailSchema = z
  .string()
  .min(1, 'Email is required')
  .email('Enter a valid email address')
  .max(255, 'Email must be at most 255 characters');

export const passwordSchema = z
  .string()
  .min(1, 'Password is required')
  .min(8, 'Password must be at least 8 characters')
  .max(100, 'Password must be at most 100 characters');

export const registerSchema = z
  .object({
    fullName: z
      .string()
      .min(1, 'Full name is required')
      .max(100, 'Full name must be at most 100 characters'),
    email: emailSchema,
    password: passwordSchema,
    confirmPassword: z.string().min(1, 'Please confirm your password'),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  });

export type RegisterFormValues = z.infer<typeof registerSchema>;

export const loginSchema = z.object({
  email: emailSchema,
  password: z.string().min(1, 'Password is required'),
});

export type LoginFormValues = z.infer<typeof loginSchema>;

export const parcelSchema = z.object({
  parcelType: z.enum(['DOCUMENT', 'FRAGILE', 'BULK'], {
    message: 'Choose a parcel type',
  }),
  senderName: z.string().min(1, 'Sender name is required'),
  recipientName: z.string().min(1, 'Recipient name is required'),
  pickupLocation: z.string().min(1, 'Pickup location is required'),
  destination: z.string().min(1, 'Destination is required'),
  weight: z.coerce
    .number({ message: 'Weight must be a number' })
    .positive('Weight must be greater than zero'),
});

export type ParcelFormValues = z.infer<typeof parcelSchema>;
export type ParcelFormInput = z.input<typeof parcelSchema>;

export const pricingSchema = z.object({
  parcelId: z.string().min(1, 'Choose a parcel'),
  distanceInKm: z.coerce
    .number({ message: 'Distance must be a number' })
    .positive('Distance must be greater than zero'),
  express: z.boolean(),
});

export type PricingFormValues = z.infer<typeof pricingSchema>;
export type PricingFormInput = z.input<typeof pricingSchema>;

export const trackingSchema = z.object({
  trackingId: z
    .string()
    .min(1, 'Enter a tracking ID')
    .regex(/^CC-[A-Za-z0-9]+$/, 'Tracking IDs look like CC-XXXXXXXX'),
});

export type TrackingFormValues = z.infer<typeof trackingSchema>;

export const riderAccountSchema = z.object({
  fullName: z
    .string()
    .min(1, 'Full name is required')
    .max(100, 'Full name must be at most 100 characters'),
  phoneNumber: z
    .string()
    .min(1, 'Phone number is required')
    .max(30, 'Phone number must be at most 30 characters'),
  email: emailSchema,
  password: passwordSchema,
});

export type RiderAccountFormValues = z.infer<typeof riderAccountSchema>;

export const riderProfileSchema = z.object({
  fullName: z
    .string()
    .min(1, 'Full name is required')
    .max(100, 'Full name must be at most 100 characters'),
  phoneNumber: z
    .string()
    .min(1, 'Phone number is required')
    .max(30, 'Phone number must be at most 30 characters'),
});

export type RiderProfileFormValues = z.infer<typeof riderProfileSchema>;

export const statusUpdateSchema = z.object({
  status: z.enum(['PICKED_UP', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED'], {
    message: 'Choose a status',
  }),
  description: z
    .string()
    .max(500, 'Description must be at most 500 characters')
    .optional()
    .or(z.literal('')),
});

export type StatusUpdateFormValues = z.infer<typeof statusUpdateSchema>;
