import { api } from './api';
import type { PricingQuote, PricingRates } from '../types';

export interface PricingRequest {
  parcelId: string;
  distanceInKm: number;
  express: boolean;
}

/** Pricing endpoints (CUSTOMER, ADMIN). */
export const pricingService = {
  async calculate(payload: PricingRequest): Promise<PricingQuote> {
    const { data } = await api.post<PricingQuote>(
      '/pricing/calculate',
      payload,
    );
    return data;
  },

  async rates(): Promise<PricingRates> {
    const { data } = await api.get<PricingRates>('/pricing/rates');
    return data;
  },
};
