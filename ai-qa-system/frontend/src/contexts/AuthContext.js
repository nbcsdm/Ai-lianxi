import React, { createContext, useState, useContext, useEffect } from 'react';
import { authAPI } from '../services/api';

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const savedToken = localStorage.getItem('token');
    const savedUser = localStorage.getItem('user');
    if (savedToken && savedUser) {
      setToken(savedToken);
      setUser(JSON.parse(savedUser));
    }
    setLoading(false);
  }, []);

  const login = (authData) => {
    setToken(authData.token);
    setUser({
      userId: authData.userId,
      username: authData.username,
      nickname: authData.nickname,
    });
    localStorage.setItem('token', authData.token);
    localStorage.setItem(
      'user',
      JSON.stringify({
        userId: authData.userId,
        username: authData.username,
        nickname: authData.nickname,
      })
    );
  };

  const logout = async () => {
    try {
      // ★ 调用后端接口，将 Token 加入 Redis 黑名单
      await authAPI.logout();
    } catch (e) {
      // 即使接口调用失败也继续清除本地状态
      console.warn('Logout API failed:', e);
    }
    setToken(null);
    setUser(null);
    localStorage.removeItem('token');
    localStorage.removeItem('user');
  };

  const isAuthenticated = !!token;

  return (
    <AuthContext.Provider value={{ user, token, loading, login, logout, isAuthenticated }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return context;
};
