import { createContext, useContext, useState } from 'react';
import api from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('krikbuzz_token'));
  const [user, setUser] = useState(() => {
    try {
      const raw = localStorage.getItem('krikbuzz_user');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });

  const saveAuth = (newToken, newUser) => {
    localStorage.setItem('krikbuzz_token', newToken);
    localStorage.setItem('krikbuzz_user', JSON.stringify(newUser));
    setToken(newToken);
    setUser(newUser);
  };

  const login = async (email, password) => {
    const { data } = await api.post('/api/auth/login', { email, password });
    saveAuth(data.token, data.user);
    return data.user;
  };

  const signup = async (name, email, password) => {
    const { data } = await api.post('/api/auth/signup', { name, email, password });
    saveAuth(data.token, data.user);
    return data.user;
  };

  const logout = () => {
    localStorage.removeItem('krikbuzz_token');
    localStorage.removeItem('krikbuzz_user');
    setToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ token, user, isAuthenticated: !!token, isAdmin: user?.role === 'ADMIN', login, signup, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
