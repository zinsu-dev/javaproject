import axios, { AxiosError } from 'axios';
import type { ApiError } from '../types';

/**
 * Centralized Axios client. No component imports axios directly —
 * everything goes through the service modules, which use this instance.
 *
 * - baseURL from VITE_API_BASE_URL (public config only, never secrets).
 * - Request interceptor attaches the Bearer token (sessionStorage).
 * - Response interceptor funnels 401s to a logout handler registered by
 *   AuthProvider (avoids an import cycle between api client ↔ context).
 */

const TOKEN_KEY = 'campus-courier.token';

export function readToken(): string | null {
  try {
    return sessionStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

export function writeToken(token: string): void {
  try {
    sessionStorage.setItem(TOKEN_KEY, token);
  } catch {
    // Private mode etc: app still works for the session via memory.
  }
}

export function clearToken(): void {
  try {
    sessionStorage.removeItem(TOKEN_KEY);
  } catch {
    // ignore
  }
}

type UnauthorizedHandler = () => void;
let unauthorizedHandler: UnauthorizedHandler | null = null;

export function onUnauthorized(handler: UnauthorizedHandler): void {
  unauthorizedHandler = handler;
}

function baseUrl(): string {
  const url = import.meta.env.VITE_API_BASE_URL as string | undefined;
  if (!url) {
    throw new Error(
      'VITE_API_BASE_URL is not set. Copy .env.example to .env and restart the dev server.',
    );
  }
  return url.replace(/\/$/, '');
}

export const api = axios.create({
  baseURL: baseUrl(),
  headers: { 'Content-Type': 'application/json' },
  timeout: 15000,
});

api.interceptors.request.use((config) => {
  const token = readToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiError>) => {
    if (error.response?.status === 401) {
      clearToken();
      unauthorizedHandler?.();
    }
    return Promise.reject(error);
  },
);

/** Narrow an unknown catch value to the backend's error shape. */
export function toApiError(error: unknown): ApiError | null {
  if (axios.isAxiosError(error)) {
    const data = (error as AxiosError<ApiError>).response?.data;
    if (data && typeof data.message === 'string') return data;
  }
  return null;
}
