import { useMutation, useQuery } from '@tanstack/react-query';
import { pricingService } from '../services/pricing.service';
import type { PricingRequest } from '../services/pricing.service';

export const pricingKeys = {
  rates: ['pricing', 'rates'] as const,
};

export function usePricingRates() {
  return useQuery({ queryKey: pricingKeys.rates, queryFn: () => pricingService.rates() });
}

export function useCalculatePricing() {
  return useMutation({
    mutationFn: (payload: PricingRequest) => pricingService.calculate(payload),
  });
}
