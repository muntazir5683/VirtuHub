import { createContext, useContext, useMemo, useState } from 'react';
import api from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('virtuhub_user');
    return raw ? JSON.parse(raw) : null;
  });

  const persist = (auth) => {
    localStorage.setItem('virtuhub_token', auth.token);
    const profile = {
      id: auth.id,
      email: auth.email,
      fullName: auth.fullName,
      role: auth.role,
      availabilityStatus: auth.availabilityStatus,
    };
    localStorage.setItem('virtuhub_user', JSON.stringify(profile));
    setUser(profile);
  };

  const login = async (email, password) => {
    const { data } = await api.post('/auth/login', { email, password });
    persist(data);
    return data;
  };

  const registerPm = async (payload) => {
    const { data } = await api.post('/auth/register-pm', payload);
    persist(data);
    return data;
  };

  const logout = () => {
    localStorage.removeItem('virtuhub_token');
    localStorage.removeItem('virtuhub_user');
    setUser(null);
  };

  const refreshMe = async () => {
    const { data } = await api.get('/users/me');
    const next = { ...user, ...data };
    localStorage.setItem('virtuhub_user', JSON.stringify(next));
    setUser(next);
    return next;
  };

  const value = useMemo(
    () => ({
      user,
      isPm: user?.role === 'PM',
      isDeveloper: user?.role === 'DEVELOPER',
      login,
      registerPm,
      logout,
      refreshMe,
    }),
    [user]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
