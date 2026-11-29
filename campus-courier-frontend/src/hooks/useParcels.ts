import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { parcelService } from '../services/parcel.service';
import type {
  CreateParcelPayload,
  UpdateParcelPayload,
  UpdateParcelStatusPayload,
} from '../types';

export const parcelKeys = {
  all: ['parcels'] as const,
  mine: ['parcels', 'mine'] as const,
  detail: (id: string) => ['parcels', id] as const,
  history: (id: string) => ['parcels', id, 'history'] as const,
  tracking: (code: string) => ['tracking', code] as const,
};

/** All parcels visible to the caller (ADMIN: all, CUSTOMER: own). */
export function useParcels() {
  return useQuery({
    queryKey: parcelKeys.mine,
    queryFn: () => parcelService.listMine(),
  });
}

export function useParcel(id: string | undefined) {
  return useQuery({
    queryKey: parcelKeys.detail(id ?? ''),
    queryFn: () => parcelService.getById(id as string),
    enabled: Boolean(id),
  });
}

export function useTracking(code: string | undefined) {
  return useQuery({
    queryKey: parcelKeys.tracking(code ?? ''),
    queryFn: () => parcelService.track(code as string),
    enabled: Boolean(code),
    retry: false,
  });
}

export function useParcelHistory(id: string | undefined) {
  return useQuery({
    queryKey: parcelKeys.history(id ?? ''),
    queryFn: () => parcelService.history(id as string),
    enabled: Boolean(id),
  });
}

export function useCreateParcel() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateParcelPayload) => parcelService.create(payload),
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: parcelKeys.mine });
    },
  });
}

export function useUpdateParcel(id: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (payload: UpdateParcelPayload) => parcelService.update(id, payload),
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: parcelKeys.mine });
      void client.invalidateQueries({ queryKey: parcelKeys.detail(id) });
    },
  });
}

export function useDeleteParcel() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => parcelService.remove(id),
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: parcelKeys.mine });
    },
  });
}

export function useAssignRider(parcelId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (riderId: string) => parcelService.assignRider(parcelId, riderId),
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: parcelKeys.mine });
      void client.invalidateQueries({ queryKey: parcelKeys.detail(parcelId) });
      void client.invalidateQueries({ queryKey: ['riders'] });
    },
  });
}

export function useChangeStatus(parcelId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (payload: UpdateParcelStatusPayload) =>
      parcelService.changeStatus(parcelId, payload),
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: parcelKeys.mine });
      void client.invalidateQueries({ queryKey: parcelKeys.detail(parcelId) });
      void client.invalidateQueries({ queryKey: parcelKeys.history(parcelId) });
      void client.invalidateQueries({ queryKey: ['riders'] });
    },
  });
}
