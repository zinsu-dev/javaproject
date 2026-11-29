import { api } from './api';
import type {
  CreateParcelPayload,
  ParcelResponse,
  StatusHistoryEntry,
  TrackingResponse,
  UpdateParcelPayload,
  UpdateParcelStatusPayload,
} from '../types';

/** Parcel endpoints. Roles enforced backend-side; see API_INTEGRATION.md. */
export const parcelService = {
  async listMine(): Promise<ParcelResponse[]> {
    // CUSTOMER sees own parcels; ADMIN sees everything.
    const { data } = await api.get<ParcelResponse[]>('/parcels');
    return data;
  },

  async create(payload: CreateParcelPayload): Promise<ParcelResponse> {
    const { data } = await api.post<ParcelResponse>('/parcels', payload);
    return data;
  },

  async getById(id: string): Promise<ParcelResponse> {
    const { data } = await api.get<ParcelResponse>(`/parcels/${id}`);
    return data;
  },

  async track(trackingId: string): Promise<TrackingResponse> {
    const { data } = await api.get<TrackingResponse>(
      `/parcels/track/${trackingId}`,
    );
    return data;
  },

  async update(id: string, payload: UpdateParcelPayload): Promise<ParcelResponse> {
    const { data } = await api.put<ParcelResponse>(`/parcels/${id}`, payload);
    return data;
  },

  async remove(id: string): Promise<void> {
    await api.delete(`/parcels/${id}`);
  },

  async assignRider(parcelId: string, riderId: string): Promise<ParcelResponse> {
    const { data } = await api.post<ParcelResponse>(
      `/parcels/${parcelId}/assign/${riderId}`,
    );
    return data;
  },

  async changeStatus(
    id: string,
    payload: UpdateParcelStatusPayload,
  ): Promise<ParcelResponse> {
    const { data } = await api.patch<ParcelResponse>(
      `/parcels/${id}/status`,
      payload,
    );
    return data;
  },

  async history(id: string): Promise<StatusHistoryEntry[]> {
    const { data } = await api.get<StatusHistoryEntry[]>(
      `/parcels/${id}/history`,
    );
    return data;
  },
};
