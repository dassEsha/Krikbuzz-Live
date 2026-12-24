import { useCallback, useMemo, useState } from 'react';
import { api } from '../api/client';
import { AuthContext } from './auth';

const TOKEN_KEY = 'krikbuzz_token';
const USER_KEY = 'krikbuzz_user';

function readInitialAuth() {
  try {
    const token = localStorage.getItem(TOKEN_KEY) || '';
    const rawUser = localStorage.getItem(USER_KEY);
    const user = rawUser ? JSON.parse(rawUser) : null;
    if (token && user) {
      return { token, user };
    }
  } catch {
    // Ignore storage errors
  }
  return { token: '', user: null };
}

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(readInitialAuth);

  const persistAuth = useCallback((data) => {
    const next = { token: data.token, user: data.user };
    try {
      localStorage.setItem(TOKEN_KEY, next.token);
      localStorage.setItem(USER_KEY, JSON.stringify(next.user));
    } catch {
      // Ignore storage errors
    }
    setAuth(next);
    return next.user;
  }, []);

  const login = useCallback(
    async (email, password) => {
      const data = await api.login({ email, password });
      return persistAuth(data);
    },
    [persistAuth]
  );

  const signup = useCallback(
    async (name, email, password) => {
      const data = await api.signup({ name, email, password });
      return persistAuth(data);
    },
    [persistAuth]
  );

  const logout = useCallback(() => {
    try {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
    } catch {
      // Ignore storage errors
    }
    setAuth({ token: '', user: null });
  }, []);

  const value = useMemo(
    () => ({
      token: auth.token,
      user: auth.user,
      isAuthenticated: Boolean(auth.token && auth.user),
      isAdmin: auth.user?.role === 'ADMIN',
      login,
      signup,
      logout,
    }),
    [auth, login, signup, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
