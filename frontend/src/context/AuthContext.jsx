import { createContext, useContext, useEffect, useState } from 'react';
import {
  fetchCurrentAthlete,
  getStoredToken,
  loginAthlete,
  registerAthlete,
  setStoredToken
} from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [athlete, setAthlete] = useState(null);
  const [loading, setLoading] = useState(Boolean(getStoredToken()));

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      setLoading(false);
      return;
    }

    fetchCurrentAthlete()
      .then((profile) => setAthlete(profile))
      .catch(() => {
        setStoredToken(null);
        setAthlete(null);
      })
      .finally(() => setLoading(false));
  }, []);

  async function login(credentials) {
    const res = await loginAthlete(credentials);
    setStoredToken(res.token);
    setAthlete(res.athlete);
    return res.athlete;
  }

  async function register(details) {
    const res = await registerAthlete(details);
    setStoredToken(res.token);
    setAthlete(res.athlete);
    return res.athlete;
  }

  function logout() {
    setStoredToken(null);
    setAthlete(null);
  }

  return (
    <AuthContext.Provider value={{ athlete, loading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
