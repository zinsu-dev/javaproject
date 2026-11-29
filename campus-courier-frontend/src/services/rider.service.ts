import { api } from './api';
import type { ParcelResponse, RiderResponse, UserResponse } from '../types';

export interface CreateRiderPayload {
  fullName: string;
  phoneNumber: string;
}

export type UpdateRiderPayload = CreateRiderPayload;

export interface CreateRiderAccountPayload extends CreateRiderPayload {
  email: string;
  password: string;
  dispatchRiderId?: string;
}


/** Rider endpoints. Management is ADMIN-only; /me/* serves the rider. */
export const riderService = {
  async list(): Promise<RiderResponse[]> {
    const { data } = await api.get<RiderResponse[]>('/riders');
    return data;
  },

  async listAvailable(): Promise<RiderResponse[]> {
    const { data } = await api.get<RiderResponse[]>('/riders/available');
    return data;
  },

  async getById(id: string): Promise<RiderResponse> {
    const { data } = await api.get<RiderResponse>(`/riders/${id}`);
    return data;
  },

  async create(payload: CreateRiderPayload): Promise<RiderResponse> {
    const { data } = await api.post<RiderResponse>('/riders', payload);
    return data;
  },

  async update(id: string, payload: UpdateRiderPayload): Promise<RiderResponse> {
    const { data } = await api.put<RiderResponse>(`/riders/${id}`, payload);
    return data;
  },

  async remove(id: string): Promise<void> {
    await api.delete(`/riders/${id}`);
  },

  async parcelsOf(riderId: string): Promise<ParcelResponse[]> {
    const { data } = await api.get<ParcelResponse[]>(
      `/riders/${riderId}/parcels`,
    );
    return data;
  },

  async myProfile(): Promise<RiderResponse> {
    const { data } = await api.get<RiderResponse>('/riders/me');
    return data;
  },

  async myParcels(): Promise<ParcelResponse[]> {
    const { data } = await api.get<ParcelResponse[]>('/riders/me/parcels');
    return data;
  },

  async createAccount(payload: CreateRiderAccountPayload): Promise<UserResponse> {
    const { data } = await api.post<UserResponse>('/admin/riders', payload);
    return data;
  },

  async listUsers(): Promise<UserResponse[]> {
    const { data } = await api.get<UserResponse[]>('/admin/users');
    return data;
  },
};
