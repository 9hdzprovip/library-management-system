import { useCallback, useEffect, useState } from 'react';
import { Pencil, Plus, Trash2, Users } from 'lucide-react';
import userApi from '../../../api/userApi';
import Button from '../../../components/common/Button/Button';
import { EmptyState, TableSkeleton } from '../../../components/common/Feedback/Feedback';
import Modal from '../../../components/common/Modal/Modal';
import StatusBadge from '../../../components/common/StatusBadge/StatusBadge';
import { formatDate } from '../../../utils/formatDate';
import { getSession } from '../../../utils/session';

function UserPage() {
  const { username: currentUsername } = getSession();
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({
    username: '',
    password: '',
    fullName: '',
    email: '',
    role: 'USER',
  });
  const [saving, setSaving] = useState(false);

  const loadUsers = useCallback(async () => {
    try {
      setLoading(true);
      setError('');
      const data = await userApi.getAll();
      setUsers(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err?.message || 'Không thể tải danh sách người dùng.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const timer = setTimeout(() => {
      loadUsers();
    }, 0);
    return () => clearTimeout(timer);
  }, [loadUsers]);

  function openModal(user = null) {
    setEditing(user);
    setForm({
      username: user?.username || '',
      password: '',
      fullName: user?.fullName || '',
      email: user?.email || '',
      role: user?.role || 'USER',
    });
    setError('');
    setIsModalOpen(true);
  }

  async function handleSave(event) {
    event.preventDefault();
    if (!form.username.trim() || !form.fullName.trim() || (!editing && !form.password)) {
      setError('Vui lòng nhập đầy đủ thông tin bắt buộc.');
      return;
    }

    try {
      setSaving(true);
      setError('');
      const payload = {
        username: form.username.trim(),
        password: form.password || 'KeepCurrentPwd123',
        fullName: form.fullName.trim(),
        email: form.email.trim() || null,
        role: form.role,
      };

      if (editing) {
        const updatePayload = {
          username: form.username.trim(),
          fullName: form.fullName.trim(),
          email: form.email.trim(),
          role: form.role,
          ...(form.password.trim() ? { password: form.password.trim() } : {}),
        };
        await userApi.update(editing.id, updatePayload);
        setFeedback(`Đã cập nhật tài khoản @${updatePayload.username}.`);
      } else {
        await userApi.create(payload);
        setFeedback(`Đã tạo tài khoản @${payload.username} (${payload.role}).`);
      }
      setIsModalOpen(false);
      await loadUsers();
    } catch (err) {
      setError(err?.message || 'Không thể lưu tài khoản.');
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(user) {
    if (!window.confirm(`Xóa tài khoản @${user.username}?`)) return;
    try {
      setError('');
      await userApi.delete(user.id);
      setFeedback(`Đã xóa tài khoản @${user.username}.`);
      await loadUsers();
    } catch (err) {
      setError(err?.message || 'Không thể xóa người dùng đang có phiếu mượn.');
    }
  }

  return (
    <section className="page-shell">
      <header className="page-header">
        <div>
          <h1 className="page-header__title">Tài khoản &amp; Phân quyền</h1>
          <p className="page-header__subtitle">
            Quản trị viên cấp tài khoản Thủ thư (LIBRARIAN), Quản trị (ADMIN) hoặc Độc giả (USER).
          </p>
        </div>
        <Button variant="primary" onClick={() => openModal(null)}>
          <Plus size={16} />
          <span>Cấp tài khoản</span>
        </Button>
      </header>

      {feedback && <div className="alert-banner alert-banner--success">{feedback}</div>}
      {error && !isModalOpen && <div className="alert-banner alert-banner--error">{error}</div>}

      {loading ? (
        <TableSkeleton rows={5} columns={6} />
      ) : users.length === 0 ? (
        <EmptyState icon={Users} title="Chưa có người dùng" description="Tạo tài khoản mới để bắt đầu." />
      ) : (
        <div className="data-table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Tên đăng nhập</th>
                <th>Họ tên</th>
                <th>Email</th>
                <th>Vai trò</th>
                <th>Ngày tạo</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}>
                  <td className="mono">#{u.id}</td>
                  <td className="mono">@{u.username}</td>
                  <td>
                    <strong>{u.fullName}</strong>
                  </td>
                  <td>{u.email || '—'}</td>
                  <td>
                    <StatusBadge status={u.role} />
                  </td>
                  <td className="mono">{formatDate(u.createdAt)}</td>
                  <td>
                    <div className="data-table__actions">
                      <Button size="sm" variant="secondary" onClick={() => openModal(u)}>
                        <Pencil size={13} />
                        <span>Sửa</span>
                      </Button>
                      <Button
                        size="sm"
                        variant="danger"
                        disabled={u.username === currentUsername}
                        title={u.username === currentUsername ? 'Không thể tự xóa tài khoản đang đăng nhập' : 'Xóa tài khoản'}
                        onClick={() => handleDelete(u)}
                      >
                        <Trash2 size={13} />
                        <span>Xóa</span>
                      </Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal
        isOpen={isModalOpen}
        title={editing ? `Cập nhật @${editing.username}` : 'Cấp tài khoản mới'}
        onClose={() => setIsModalOpen(false)}
      >
        <form className="form-stack" onSubmit={handleSave}>
          {error && <div className="alert-banner alert-banner--error">{error}</div>}
          <div className="form-grid-2">
            <div className="form-field">
              <label className="form-field__label" htmlFor="u-username">
                Tên đăng nhập *
              </label>
              <input
                id="u-username"
                className="control-input mono"
                value={form.username}
                onChange={(e) => setForm((p) => ({ ...p, username: e.target.value }))}
                required
              />
            </div>
            <div className="form-field">
              <label className="form-field__label" htmlFor="u-role">
                Vai trò *
              </label>
              <select
                id="u-role"
                className="control-select"
                value={form.role}
                onChange={(e) => setForm((p) => ({ ...p, role: e.target.value }))}
              >
                <option value="USER">USER (Độc giả)</option>
                <option value="LIBRARIAN">LIBRARIAN (Thủ thư)</option>
                <option value="ADMIN">ADMIN (Quản trị)</option>
              </select>
            </div>
          </div>

          <div className="form-field">
            <label className="form-field__label" htmlFor="u-fullname">
              Họ và tên *
            </label>
            <input
              id="u-fullname"
              className="control-input"
              value={form.fullName}
              onChange={(e) => setForm((p) => ({ ...p, fullName: e.target.value }))}
              required
            />
          </div>

          <div className="form-field">
            <label className="form-field__label" htmlFor="u-email">
              Email
            </label>
            <input
              id="u-email"
              type="email"
              className="control-input"
              value={form.email}
              onChange={(e) => setForm((p) => ({ ...p, email: e.target.value }))}
            />
          </div>

          <div className="form-field">
            <label className="form-field__label" htmlFor="u-password">
              {editing ? 'Mật khẩu mới (để trống nếu giữ nguyên)' : 'Mật khẩu *'}
            </label>
            <input
              id="u-password"
              type="password"
              className="control-input"
              value={form.password}
              onChange={(e) => setForm((p) => ({ ...p, password: e.target.value }))}
              required={!editing}
            />
          </div>

          <div className="form-actions">
            <Button variant="secondary" onClick={() => setIsModalOpen(false)}>
              Hủy
            </Button>
            <Button type="submit" variant="primary" loading={saving}>
              Lưu tài khoản
            </Button>
          </div>
        </form>
      </Modal>
    </section>
  );
}

export default UserPage;
