import { useCallback, useEffect, useState } from 'react';
import { Pencil, PenTool, Plus, Trash2 } from 'lucide-react';
import authorApi from '../../../api/authorApi';
import Button from '../../../components/common/Button/Button';
import { EmptyState, TableSkeleton } from '../../../components/common/Feedback/Feedback';
import Modal from '../../../components/common/Modal/Modal';
import { getSession, isAdminRole, isStaffRole } from '../../../utils/session';

function AuthorPage() {
  const { role } = getSession();
  const isStaff = isStaffRole(role);
  const isAdmin = isAdminRole(role);

  const [authors, setAuthors] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [name, setName] = useState('');
  const [biography, setBiography] = useState('');
  const [saving, setSaving] = useState(false);

  const loadAuthors = useCallback(async () => {
    try {
      setLoading(true);
      setError('');
      const data = await authorApi.getAll();
      setAuthors(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err?.message || 'Không thể tải danh sách tác giả.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const timer = setTimeout(() => {
      loadAuthors();
    }, 0);
    return () => clearTimeout(timer);
  }, [loadAuthors]);

  function openModal(author = null) {
    setEditing(author);
    setName(author?.name || '');
    setBiography(author?.biography || '');
    setError('');
    setIsModalOpen(true);
  }

  async function handleSave(event) {
    event.preventDefault();
    if (!name.trim()) {
      setError('Tên tác giả không được để trống.');
      return;
    }
    try {
      setSaving(true);
      setError('');
      if (editing) {
        await authorApi.update(editing.id, { name: name.trim(), biography: biography.trim() });
        setFeedback(`Đã cập nhật tác giả "${name.trim()}".`);
      } else {
        await authorApi.create({ name: name.trim(), biography: biography.trim() });
        setFeedback(`Đã thêm tác giả "${name.trim()}".`);
      }
      setIsModalOpen(false);
      await loadAuthors();
    } catch (err) {
      setError(err?.message || 'Không thể lưu tác giả.');
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(author) {
    if (!window.confirm(`Xóa tác giả "${author.name}"?`)) return;
    try {
      setError('');
      await authorApi.delete(author.id);
      setFeedback(`Đã xóa tác giả "${author.name}".`);
      await loadAuthors();
    } catch (err) {
      setError(err?.message || 'Không thể xóa tác giả đang có sách tham chiếu.');
    }
  }

  return (
    <section className="page-shell">
      <header className="page-header">
        <div>
          <h1 className="page-header__title">Danh mục Tác giả</h1>
          <p className="page-header__subtitle">Quản lý thông tin giảng viên, tác giả biên soạn giáo trình và sách chuyên khảo.</p>
        </div>
        {isStaff && (
          <Button variant="primary" onClick={() => openModal(null)}>
            <Plus size={16} />
            <span>Thêm tác giả</span>
          </Button>
        )}
      </header>

      {feedback && <div className="alert-banner alert-banner--success">{feedback}</div>}
      {error && !isModalOpen && <div className="alert-banner alert-banner--error">{error}</div>}

      {loading ? (
        <TableSkeleton rows={5} columns={4} />
      ) : authors.length === 0 ? (
        <EmptyState icon={PenTool} title="Chưa có tác giả nào" description="Thêm tác giả để gán cho đầu sách mới." />
      ) : (
        <div className="data-table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Tên tác giả</th>
                <th>Tiểu sử / Đơn vị</th>
                {isStaff && <th>Thao tác</th>}
              </tr>
            </thead>
            <tbody>
              {authors.map((a) => (
                <tr key={a.id}>
                  <td className="mono">#{a.id}</td>
                  <td>
                    <strong>{a.name}</strong>
                  </td>
                  <td className="text-secondary">{a.biography || '—'}</td>
                  {isStaff && (
                    <td>
                      <div className="data-table__actions">
                        <Button size="sm" variant="secondary" onClick={() => openModal(a)}>
                          <Pencil size={13} />
                          <span>Sửa</span>
                        </Button>
                        {isAdmin && (
                          <Button size="sm" variant="danger" onClick={() => handleDelete(a)}>
                            <Trash2 size={13} />
                            <span>Xóa</span>
                          </Button>
                        )}
                      </div>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal
        isOpen={isModalOpen}
        title={editing ? 'Cập nhật tác giả' : 'Thêm tác giả mới'}
        onClose={() => setIsModalOpen(false)}
      >
        <form className="form-stack" onSubmit={handleSave}>
          {error && <div className="alert-banner alert-banner--error">{error}</div>}
          <div className="form-field">
            <label className="form-field__label" htmlFor="author-name">
              Tên tác giả *
            </label>
            <input
              id="author-name"
              className="control-input"
              value={name}
              onChange={(e) => setName(e.target.value)}
              required
            />
          </div>
          <div className="form-field">
            <label className="form-field__label" htmlFor="author-bio">
              Tiểu sử / Đơn vị công tác
            </label>
            <textarea
              id="author-bio"
              className="control-textarea"
              value={biography}
              onChange={(e) => setBiography(e.target.value)}
            />
          </div>
          <div className="form-actions">
            <Button variant="secondary" onClick={() => setIsModalOpen(false)}>
              Hủy
            </Button>
            <Button type="submit" variant="primary" loading={saving}>
              Lưu thông tin
            </Button>
          </div>
        </form>
      </Modal>
    </section>
  );
}

export default AuthorPage;
