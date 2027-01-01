import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi } from '../api/authApi';

const TOKEN_STORAGE_KEY = 'lt_identity_jwt';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_STORAGE_KEY));
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(Boolean(localStorage.getItem(TOKEN_STORAGE_KEY)));
  const [error, setError] = useState(null);

  const clearSession = useCallback(() => {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    setToken(null);
    setUser(null);
  }, []);

  const loadSession = useCallback(
    async (activeToken) => {
      if (!activeToken) {
        setLoading(false);
        return;
      }
      setLoading(true);
      setError(null);
      try {
        await authApi.validateToken(activeToken);
        const { data } = await authApi.getMe(activeToken);
        setUser(data);
      } catch (err) {
        clearSession();
        setError(err.message);
      } finally {
        setLoading(false);
      }
    },
    [clearSession]
  );

  const applyToken = useCallback(async (newToken) => {
    localStorage.setItem(TOKEN_STORAGE_KEY, newToken);
    setToken(newToken);
    const { data } = await authApi.getMe(newToken);
    setUser(data);
    return data;
  }, []);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    const callbackToken = params.get('token');
    const callbackError = params.get('error');

    if (callbackError) {
      setError(`OAuth2 login failed: ${callbackError}`);
      window.history.replaceState({}, '', '/');
      setLoading(false);
      return;
    }

    if (callbackToken) {
      window.history.replaceState({}, '', '/');
      setLoading(true);
      applyToken(callbackToken)
        .catch((err) => {
          clearSession();
          setError(err.message);
        })
        .finally(() => setLoading(false));
      return;
    }

    if (token && !user) {
      loadSession(token);
    }
  }, [token, user, loadSession, applyToken, clearSession]);

  const login = useCallback(
    async (email, password) => {
      setError(null);
      const { data } = await authApi.login(email, password);
      return applyToken(data.token);
    },
    [applyToken]
  );

  const register = useCallback(
    async (email, password, accountType = 'B2C') => {
      setError(null);
      const { data } =
        accountType === 'B2B'
          ? await authApi.registerB2B(email, password)
          : await authApi.registerB2C(email, password);
      return applyToken(data.token);
    },
    [applyToken]
  );

  const logout = useCallback(async () => {
    if (token) {
      try {
        await authApi.logout(token);
      } catch {
        // Always clear local session even if token already expired
      }
    }
    clearSession();
  }, [token, clearSession]);

  return (
    <AuthContext.Provider
      value={{
        token,
        user,
        loading,
        error,
        isAuthenticated: Boolean(token && user),
        login,
        register,
        logout,
        refreshProfile: () => loadSession(token),
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return ctx;
}
