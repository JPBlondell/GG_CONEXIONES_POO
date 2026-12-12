import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import {
  clearSession,
  getStoredAsesor,
  getToken,
  registerUnauthorizedHandler,
  setSession,
} from '../api/client';
import { authApi } from '../api/endpoints';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setTokenState] = useState(() => getToken());
  const [asesor, setAsesor] = useState(() => getStoredAsesor());
  const [loading, setLoading] = useState(() => Boolean(getToken()));

  const logout = useCallback(() => {
    clearSession();
    setTokenState('');
    setAsesor(null);
  }, []);

  const refreshProfile = useCallback(async () => {
    const activeToken = getToken();
    if (!activeToken) {
      setLoading(false);
      return null;
    }
    try {
      const perfil = await authApi.me();
      setSession(activeToken, perfil);
      setAsesor(perfil);
      setTokenState(activeToken);
      return perfil;
    } catch {
      logout();
      return null;
    } finally {
      setLoading(false);
    }
  }, [logout]);

  useEffect(() => {
    registerUnauthorizedHandler(() => {
      setTokenState('');
      setAsesor(null);
    });
  }, []);

  useEffect(() => {
    if (getToken()) {
      refreshProfile();
    } else {
      setLoading(false);
    }
  }, [refreshProfile]);

  const login = useCallback(async (correo, contrasena) => {
    const res = await authApi.login({ correo, contrasena });
    setSession(res.token, res.asesor);
    setTokenState(res.token);
    setAsesor(res.asesor);
    return res;
  }, []);

  const registrar = useCallback(async (payload) => {
    const res = await authApi.registro(payload);
    setSession(res.token, res.asesor);
    setTokenState(res.token);
    setAsesor(res.asesor);
    return res;
  }, []);

  const value = useMemo(
    () => ({
      token,
      asesor,
      isAuthenticated: Boolean(token),
      loading,
      login,
      registrar,
      logout,
      refreshProfile,
    }),
    [token, asesor, loading, login, registrar, logout, refreshProfile]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth debe usarse dentro de AuthProvider');
  }
  return ctx;
}
