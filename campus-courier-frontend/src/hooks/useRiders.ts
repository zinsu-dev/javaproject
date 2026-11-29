import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { riderService } from '../services/rider.service';
import type { CreateRiderAccountPayload, CreateRiderPayload, UpdateRiderPayload } from '../services/rider.service';

export const riderKeys = {
  all: ['riders'] as const,
  available: ['riders', 'available'] as const,
  detail: (id: string) => ['riders', id] as const,
  parcels: (id: string) => ['riders', id, 'parcels'] as const,
  me: ['riders', 'me'] as const,
  myParcels: ['riders', 'me', 'parcels'] as const,
  users: ['admin', 'users'] as const,
};

export function useRiders() {
  return useQuery({ queryKey: riderKeys.all, queryFn: () => riderService.list() });
}

export function useAvailableRiders() {
  return useQuery({
    queryKey: riderKeys.available,
    queryFn: () => riderService.listAvailable(),
  });
}

export function useRider(id: string | undefined) {
  return useQuery({
    queryKey: riderKeys.detail(id ?? ''),
    queryFn: () => riderService.getById(id as string),
    enabled: Boolean(id),
  });
}

export function useRiderParcels(riderId: string | undefined) {
  return useQuery({
    queryKey: riderKeys.parcels(riderId ?? ''),
    queryFn: () => riderService.parcelsOf(riderId as string),
    enabled: Boolean(riderId),
  });
}

export function useMyRiderProfile() {
  return useQuery({ queryKey: riderKeys.me, queryFn: () => riderService.myProfile() });
}

export function useMyRiderParcels() {
  return useQuery({
    queryKey: riderKeys.myParcels,
    queryFn: () => riderService.myParcels(),
  });
}

export function useCreateRider() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateRiderPayload) => riderService.create(payload),
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: riderKeys.all });
      void client.invalidateQueries({ queryKey: riderKeys.available });
    },
  });
}

export function useUpdateRider(id: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (payload: UpdateRiderPayload) => riderService.update(id, payload),
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: riderKeys.all });
      void client.invalidateQueries({ queryKey: riderKeys.detail(id) });
    },
  });
}

export function useDeleteRider() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => riderService.remove(id),
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: riderKeys.all });
      void client.invalidateQueries({ queryKey: riderKeys.available });
    },
  });
}

export function useCreateRiderAccount() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateRiderAccountPayload) =>
      riderService.createAccount(payload),
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: riderKeys.all });
      void client.invalidateQueries({ queryKey: riderKeys.users });
    },
  });
}

export function useAdminUsers() {
  return useQuery({ queryKey: riderKeys.users, queryFn: () => riderService.listUsers() });
}
