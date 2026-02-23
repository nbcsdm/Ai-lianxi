import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { authAPI } from '../services/api';

const RegisterPage = () => {
  const [formData, setFormData] = useState({
    username: '',
    password: '',
    confirmPassword: '',
    email: '',
    nickname: '',
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const { login } = useAuth();
  const navigate = useNavigate();

  const handleChange = (e) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
    setError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');

    if (formData.password !== formData.confirmPassword) {
      setError('两次输入的密码不一致');
      setLoading(false);
      return;
    }

    try {
      const { confirmPassword, ...registerData } = formData;
      const response = await authAPI.register(registerData);
      login(response.data.data);
      navigate('/');
    } catch (err) {
      setError(err.response?.data?.message || '注册失败，请重试');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-container">
      <div className="auth-bg-grid" />
      <div className="auth-card">
        <div className="auth-logo">✨</div>
        <h1>创建账号</h1>
        <p className="subtitle">注册后即可体验 AI 智能问答</p>

        {error && <div className="error-message">⚠ {error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>用户名 *</label>
            <div className="input-wrapper">
              <input
                type="text"
                name="username"
                value={formData.username}
                onChange={handleChange}
                placeholder="3-50个字符"
                required
              />
              <span className="input-icon">👤</span>
            </div>
          </div>

          <div className="form-group">
            <label>密码 *</label>
            <div className="input-wrapper">
              <input
                type="password"
                name="password"
                value={formData.password}
                onChange={handleChange}
                placeholder="至少6个字符"
                required
              />
              <span className="input-icon">🔒</span>
            </div>
          </div>

          <div className="form-group">
            <label>确认密码 *</label>
            <div className="input-wrapper">
              <input
                type="password"
                name="confirmPassword"
                value={formData.confirmPassword}
                onChange={handleChange}
                placeholder="再次输入密码"
                required
              />
              <span className="input-icon">🔐</span>
            </div>
          </div>

          <div className="form-group">
            <label>昵称</label>
            <div className="input-wrapper">
              <input
                type="text"
                name="nickname"
                value={formData.nickname}
                onChange={handleChange}
                placeholder="可选，用于显示"
              />
              <span className="input-icon">😊</span>
            </div>
          </div>

          <div className="form-group">
            <label>邮箱</label>
            <div className="input-wrapper">
              <input
                type="email"
                name="email"
                value={formData.email}
                onChange={handleChange}
                placeholder="可选"
              />
              <span className="input-icon">📧</span>
            </div>
          </div>

          <button type="submit" className="btn-primary" disabled={loading}>
            {loading ? (
              <span className="btn-loading">
                <span className="btn-spinner" />
                注册中...
              </span>
            ) : '注 册'}
          </button>
        </form>

        <div className="auth-switch">
          已有账号？{' '}
          <a onClick={() => navigate('/login')}>立即登录 →</a>
        </div>
      </div>
    </div>
  );
};

export default RegisterPage;
