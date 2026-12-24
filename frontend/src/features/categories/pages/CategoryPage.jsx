import { useCallback, useEffect, useState } from 'react';
import { Pencil, Plus, Tags, Trash2 } from 'lucide-react';
import categoryApi from '../../../api/categoryApi';
import Button from '../../../components/common/Button/Button';
import { EmptyState, TableSkeleton } from '../../../components/common/Feedback/Feedback';
import Modal from '../../../components/common/Modal/Modal';
import { getSession, isAdminRole, isStaffRole } from '../../../utils/session';

function CategoryPage() {
  const { role } = getSession();
  const isStaff = isStaffRole(role);
  const isAdmin = isAdminRole(role);

  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [saving, setSaving] = useState(false);

  const loadCategories = useCallback(async () => {
    try {
      setLoading(true);
      setError('');
      const data = await categoryApi.getAll();
      setCategories(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err?.message || 'Không thể tải danh sách thể loại.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const timer = setTimeout(() => {
      loadCategories();
    }, 0);
    return () => clearTimeout(timer);
  }, [loadCategories]);

  function openModal(cat = null) {
    setEditing(cat);
    setName(cat?.name || '');
    setDescription(cat?.description || '');
    setError('');
    setIsModalOpen(true);
  }

  async function handleSave(event) {
    event.preventDefault();
    if (!name.trim()) {
      setError('Tên thể loại không được để trống.');
      return;
    }
    try {
      setSaving(true);
      setError('');
      if (editing) {
        await categoryApi.update(editing.id, { name: name.trim(), description: description.trim() });
        setFeedback(`Đã cập nhật thể loại "${name.trim()}".`);
      } else {
        await categoryApi.create({ name: name.trim(), description: description.trim() });
        setFeedback(`Đã thêm thể loại "${name.trim()}".`);
      }
      setIsModalOpen(false);
      await loadCategories();
    } catch (err) {
      setError(err?.message || 'Không thể lưu thể loại.');
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(cat) {
    if (!window.confirm(`Xóa thể loại "${cat.name}"?`)) return;
    try {
      setError('');
      await categoryApi.delete(cat.id);
      setFeedback(`Đã xóa thể loại "${cat.name}".`);
      await loadCategories();
    } catch (err) {
      setError(err?.message || 'Không thể xóa thể loại đang được sử dụng.');
    }
  }

  return (
    <section className="page-shell">
      <header className="page-header">
        <div>
          <h1 className="page-header__title">Danh mục Thể loại</h1>
          <p className="page-header__subtitle">Phân loại học liệu theo ngành học, bộ môn và chuyên đề kỹ thuật.</p>
        </div>
        {isStaff && (
          <Button variant="primary" onClick={() => openModal(null)}>
            <Plus size={16} />
            <span>Thêm thể loại</span>
          </Button>
        )}
      </header>

      {feedback && <div className="alert-banner alert-banner--success">{feedback}</div>}
      {error && !isModalOpen && <div className="alert-banner alert-banner--error">{error}</div>}

      {loading ? (
        <TableSkeleton rows={5} columns={4} />
      ) : categories.length === 0 ? (
        <EmptyState icon={Tags} title="Chưa có thể loại nào" description="Thêm thể loại để phân nhóm tài liệu thư viện." />
      ) : (
        <div className="data-table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Tên thể loại</th>
                <th>Mô tả</th>
                {isStaff && <th>Thao tác</th>}
              </tr>
            </thead>
            <tbody>
              {categories.map((c) => (
                <tr key={c.id}>
                  <td className="mono">#{c.id}</td>
                  <td>
                    <strong>{c.name}</strong>
                  </td>
                  <td className="text-secondary">{c.description || '—'}</td>
                  {isStaff && (
                    <td>
                      <div className="data-table__actions">
                        <Button size="sm" variant="secondary" onClick={() => openModal(c)}>
                          <Pencil size={13} />
                          <span>Sửa</span>
                        </Button>
                        {isAdmin && (
                          <Button size="sm" variant="danger" onClick={() => handleDelete(c)}>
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
        title={editing ? 'Cập nhật thể loại' : 'Thêm thể loại mới'}
        onClose={() => setIsModalOpen(false)}
      >
        <form className="form-stack" onSubmit={handleSave}>
          {error && <div className="alert-banner alert-banner--error">{error}</div>}
          <div className="form-field">
            <label className="form-field__label" htmlFor="cat-name">
              Tên thể loại *
            </label>
            <input
              id="cat-name"
              className="control-input"
              value={name}
              onChange={(e) => setName(e.target.value)}
              required
            />
          </div>
          <div className="form-field">
            <label className="form-field__label" htmlFor="cat-desc">
              Mô tả
            </label>
            <textarea
              id="cat-desc"
              className="control-textarea"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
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

export default CategoryPage;
