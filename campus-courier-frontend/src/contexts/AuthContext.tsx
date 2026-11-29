import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from 'react';
import type { ReactNode } from 'react';
import { clearToken, onUnauthorized, readToken, writeToken } from '../services/api';
import { authService } from '../services/auth.service';
import type { UserResponse } from '../types';

interface AuthState {
  user: UserResponse | null;
  token: string | null;
  isLoading: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (fullName: string, email: string, password: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthState | null>(null);

/**
 * Session-scoped authentication. The JWT lives in sessionStorage (cleared
 * when the tab closes) — never in logs, never in a cookie the backend
 * doesn't expect. No refresh tokens exist server-side, so an expired
 * token simply means "log in again" (the api client 401-handler calls
 * logout() automatically).
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserResponse | null>(null);
  const [token, setToken] = useState<string | null>(() => readToken());
  const [isLoading, setIsLoading] = useState<boolean>(() => readToken() !== null);

  const logout = useCallback(() => {
    clearToken();
    setToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    onUnauthorized(logout);
  }, [logout]);

  // Rehydrate the profile on reload when a token is stored.
  useEffect(() => {
    if (!token) {
      setIsLoading(false);
      return;
    }
    let cancelled = false;
    authService
      .me()
      .then((profile) => {
        if (!cancelled) setUser(profile);
      })
      .catch(() => {
        if (!cancelled) logout();
      })
      .finally(() => {
        if (!cancelled) setIsLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [token, logout]);

  const login = useCallback(async (email: string, password: string) => {
    const response = await authService.login({ email, password });
    writeToken(response.accessToken);
    setToken(response.accessToken);
    setUser(response.user);
  }, []);

  const register = useCallback(
    async (fullName: string, email: string, password: string) => {
      const response = await authService.register({ fullName, email, password });
      writeToken(response.accessToken);
      setToken(response.accessToken);
      setUser(response.user);
    },
    [],
  );

  const value = useMemo(
    () => ({ user, token, isLoading, login, register, logout }),
    [user, token, isLoading, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside <AuthProvider>');
  return context;
}
