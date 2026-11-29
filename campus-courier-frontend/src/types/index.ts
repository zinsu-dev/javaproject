/**
 * TypeScript mirrors of the backend DTOs (docs/API_INTEGRATION.md).
 * Field names and shapes match the JSON exactly — never invent fields.
 */

export type UserRole = 'ADMIN' | 'RIDER' | 'CUSTOMER';

export interface UserResponse {
  id: string;
  fullName: string;
  email: string;
  role: UserRole;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: 'Bearer';
  expiresIn: number;
  user: UserResponse;
}

export type ParcelType = 'DOCUMENT' | 'FRAGILE' | 'BULK';

export type DeliveryStatus =
  | 'PENDING'
  | 'ASSIGNED'
  | 'PICKED_UP'
  | 'IN_TRANSIT'
  | 'DELIVERED'
  | 'CANCELLED';

export interface ParcelResponse {
  id: string;
  trackingId: string;
  senderName: string;
  recipientName: string;
  pickupLocation: string;
  destination: string;
  weight: number;
  parcelType: ParcelType;
  status: DeliveryStatus;
  handlingFee: number;
  totalFee: number;
}

export interface CreateParcelPayload {
  parcelType: ParcelType;
  senderName: string;
  recipientName: string;
  pickupLocation: string;
  destination: string;
  weight: number;
}

export type UpdateParcelPayload = Omit<
  CreateParcelPayload,
  'parcelType'
>;

export interface UpdateParcelStatusPayload {
  status: 'PICKED_UP' | 'IN_TRANSIT' | 'DELIVERED' | 'CANCELLED';
  description?: string;
}

export interface StatusHistoryEntry {
  id: string;
  status: DeliveryStatus;
  description: string | null;
  changedAt: string;
}

export interface TrackingResponse {
  parcel: ParcelResponse;
  rider: RiderResponse | null;
  history: StatusHistoryEntry[];
}

export interface RiderResponse {
  id: string;
  fullName: string;
  phoneNumber: string;
  available: boolean;
}

export interface PricingQuote {
  trackingId: string;
  parcelType: ParcelType;
  weight: number;
  distanceInKm: number;
  handlingFee: number;
  weightCharge: number;
  distanceCharge: number;
  expressSurcharge: number;
  totalFee: number;
  currency: string;
}

export interface PricingRates {
  weightRatePerKg: number;
  distanceRatePerKm: number;
  expressSurchargePercentage: number;
}

export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
}
