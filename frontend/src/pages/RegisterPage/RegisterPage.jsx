import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import authApi from '../../api/authApi';
import Button from '../../components/common/Button/Button';
import { saveSession } from '../../utils/session';
import '../AuthPages.css';

function RegisterPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState({
    username: '',
    fullName: '',
    email: '',
    password: '',
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  function updateField(field, value) {
    setForm((prev) => ({ ...prev, [field]: value }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (form.username.trim().length < 3 || form.password.length < 6 || !form.fullName.trim() || !form.email.trim()) {
      setError('Vui lòng nhập đầy đủ thông tin (tên đăng nhập ≥ 3 ký tự, mật khẩu ≥ 6 ký tự).');
      return;
    }

    try {
      setLoading(true);
      setError('');
      const response = await authApi.register({
        username: form.username.trim(),
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        password: form.password,
      });
      saveSession(response);
      navigate('/', { replace: true });
    } catch (err) {
      setError(err?.message || 'Đăng ký thất bại.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <form className="auth-form" onSubmit={handleSubmit} noValidate>
      <div className="auth-form__header">
        <h2>Đăng ký tài khoản bạn đọc</h2>
        <p>Tài khoản tự đăng ký được cấp quyền Độc giả (USER) để tra cứu, mượn và đặt giữ chỗ sách.</p>
      </div>

      {error && (
        <div className="alert-banner alert-banner--error" role="alert">
          {error}
        </div>
      )}

      <div className="form-field">
        <label className="form-field__label" htmlFor="reg-fullname">
          Họ và tên
        </label>
        <input
          id="reg-fullname"
          className="control-input"
          type="text"
          value={form.fullName}
          onChange={(e) => updateField('fullName', e.target.value)}
          placeholder="Nguyễn Văn An"
          required
        />
      </div>

      <div className="form-field">
        <label className="form-field__label" htmlFor="reg-username">
          Tên đăng nhập
        </label>
        <input
          id="reg-username"
          className="control-input"
          type="text"
          autoComplete="username"
          value={form.username}
          onChange={(e) => updateField('username', e.target.value)}
          placeholder="Tối thiểu 3 ký tự"
          required
        />
      </div>

      <div className="form-field">
        <label className="form-field__label" htmlFor="reg-email">
          Email
        </label>
        <input
          id="reg-email"
          className="control-input"
          type="email"
          autoComplete="email"
          value={form.email}
          onChange={(e) => updateField('email', e.target.value)}
          placeholder="sinhvien@hust.edu.vn"
          required
        />
      </div>

      <div className="form-field">
        <label className="form-field__label" htmlFor="reg-password">
          Mật khẩu
        </label>
        <input
          id="reg-password"
          className="control-input"
          type="password"
          autoComplete="new-password"
          value={form.password}
          onChange={(e) => updateField('password', e.target.value)}
          placeholder="Tối thiểu 6 ký tự"
          required
        />
      </div>

      <Button type="submit" variant="primary" size="lg" loading={loading}>
        {loading ? 'Đang tạo tài khoản...' : 'Tạo tài khoản bạn đọc'}
      </Button>

      <p className="auth-form__footer">
        Đã có tài khoản? <Link to="/login">Quay lại đăng nhập</Link>
      </p>
    </form>
  );
}

export default RegisterPage;
