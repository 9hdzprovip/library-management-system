import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import authApi from '../../api/authApi';
import Button from '../../components/common/Button/Button';
import { saveSession } from '../../utils/session';
import '../AuthPages.css';

const DEMO_ACCOUNTS = [
  { label: 'Độc giả (student1)', username: 'student1', password: 'User@123' },
  { label: 'Thủ thư (librarian)', username: 'librarian', password: 'Librarian@123' },
  { label: 'Quản trị (admin)', username: 'admin', password: 'Admin@123' },
];

function LoginPage() {
  const navigate = useNavigate();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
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
      navigate('/', { replace: true });
    } catch (err) {
      setError(err?.message || 'Đăng nhập thất bại.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <form className="auth-form" onSubmit={handleSubmit} noValidate>
      <div className="auth-form__header">
        <h2>Đăng nhập hệ thống</h2>
        <p>Sử dụng tài khoản bạn đọc hoặc thủ thư để truy cập cổng lưu thông.</p>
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
          placeholder="Ví dụ: student1"
          required
        />
      </div>

      <div className="form-field">
        <label className="form-field__label" htmlFor="login-password">
          Mật khẩu
        </label>
        <input
          id="login-password"
          className="control-input"
          type="password"
          autoComplete="current-password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          placeholder="Nhập mật khẩu"
          required
        />
      </div>

      <Button type="submit" variant="primary" size="lg" loading={loading}>
        {loading ? 'Đang xác thực...' : 'Đăng nhập'}
      </Button>

      <div className="auth-form__demo">
        <span className="auth-form__demo-label">Điền nhanh tài khoản demo (seed V2):</span>
        <div className="auth-form__demo-chips">
          {DEMO_ACCOUNTS.map((acc) => (
            <button
              key={acc.username}
              type="button"
              className="auth-form__demo-btn"
              onClick={() => {
                setUsername(acc.username);
                setPassword(acc.password);
                setError('');
              }}
            >
              {acc.label}
            </button>
          ))}
        </div>
      </div>

      <p className="auth-form__footer">
        Chưa có tài khoản bạn đọc? <Link to="/register">Đăng ký ngay</Link>
      </p>
    </form>
  );
}

export default LoginPage;
