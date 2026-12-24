import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff } from 'lucide-react';
import authApi from '../../api/authApi';
import Button from '../../components/common/Button/Button';
import { saveSession } from '../../utils/session';
import '../AuthPages.css';

function LoginPage() {
  const navigate = useNavigate();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    if (!username.trim() || !password) {
      setError('Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.');
      return;
    }

    try {
      setLoading(true);
      setError('');
      const response = await authApi.login({ username: username.trim(), password });
      saveSession(response);
      if (!rememberMe) {
        localStorage.removeItem('refreshToken');
      }
      navigate('/', { replace: true });
    } catch (err) {
      setError(err?.message || 'Tên đăng nhập hoặc mật khẩu không đúng.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <form className="auth-form" onSubmit={handleSubmit} noValidate>
      <div className="auth-form__header">
        <h2>Đăng nhập</h2>
        <p>Sử dụng tài khoản bạn đọc hoặc cán bộ thư viện.</p>
      </div>

      {error && (
        <div className="alert-banner alert-banner--error" role="alert">
          {error}
        </div>
      )}

      <div className="form-field">
        <label className="form-field__label" htmlFor="login-username">
          Tên đăng nhập
        </label>
        <input
          id="login-username"
          className="control-input"
          type="text"
          autoComplete="username"
          value={username}
          onChange={(e) => setUsername(e.target.value)}
          placeholder="Nhập tên đăng nhập"
          required
        />
      </div>

      <div className="form-field">
        <label className="form-field__label" htmlFor="login-password">
          Mật khẩu
        </label>
        <div className="password-input-wrap">
          <input
            id="login-password"
            className="control-input"
            type={showPassword ? 'text' : 'password'}
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="Nhập mật khẩu"
            required
          />
          <button
            type="button"
            className="password-toggle-btn"
            onClick={() => setShowPassword((v) => !v)}
            aria-label={showPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
          >
            {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
          </button>
        </div>
      </div>

      <div className="auth-form__row">
        <label className="auth-form__remember">
          <input
            type="checkbox"
            checked={rememberMe}
            onChange={(e) => setRememberMe(e.target.checked)}
          />
          <span>Duy trì đăng nhập</span>
        </label>
        <span className="auth-form__help">Quên mật khẩu? Liên hệ quầy thủ thư</span>
      </div>

      <Button type="submit" variant="primary" size="lg" loading={loading} className="auth-form__submit">
        {loading ? 'Đang xác thực...' : 'Đăng nhập'}
      </Button>

      <p className="auth-form__footer">
        Chưa có tài khoản bạn đọc? <Link to="/register">Đăng ký tại đây</Link>
      </p>
    </form>
  );
}

export default LoginPage;
