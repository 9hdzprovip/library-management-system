import { useEffect, useState } from 'react';
import Button from '../../../components/common/Button/Button';

function BookForm({ initialData, authors, categories, onSave, onCancel, saving }) {
  const [form, setForm] = useState({
    isbn: '',
    title: '',
    description: '',
    publisher: '',
    publishYear: new Date().getFullYear(),
    quantity: 1,
    availableQuantity: 1,
    authorId: '',
    categoryId: '',
    coverUrl: '',
  });
  const [localError, setLocalError] = useState('');

  useEffect(() => {
    if (initialData) {
      setForm({
        isbn: initialData.isbn || '',
        title: initialData.title || '',
        description: initialData.description || '',
        publisher: initialData.publisher || '',
        publishYear: initialData.publishYear ?? new Date().getFullYear(),
        quantity: initialData.quantity ?? 1,
        availableQuantity: initialData.availableQuantity ?? 1,
        authorId: initialData.authorId ? String(initialData.authorId) : '',
        categoryId: initialData.categoryId ? String(initialData.categoryId) : '',
        coverUrl: initialData.coverUrl || '',
      });
    } else {
      setForm({
        isbn: '',
        title: '',
        description: '',
        publisher: '',
        publishYear: new Date().getFullYear(),
        quantity: 1,
        availableQuantity: 1,
        authorId: authors[0]?.id ? String(authors[0].id) : '',
        categoryId: categories[0]?.id ? String(categories[0].id) : '',
        coverUrl: '',
      });
    }
    setLocalError('');
  }, [initialData, authors, categories]);

  function handleChange(field, value) {
    setForm((prev) => ({ ...prev, [field]: value }));
  }

  function handleSubmit(event) {
    event.preventDefault();
    const qty = Number(form.quantity);
    const avail = Number(form.availableQuantity);

    if (!form.title.trim()) {
      setLocalError('Tiêu đề sách không được để trống.');
      return;
    }
    if (!form.authorId || !form.categoryId) {
      setLocalError('Vui lòng chọn tác giả và thể loại.');
      return;
    }
    if (qty < 0 || avail < 0 || avail > qty) {
      setLocalError('Số lượng còn lại phải từ 0 đến tổng số lượng.');
      return;
    }

    onSave({
      isbn: form.isbn.trim() || null,
      coverUrl: form.coverUrl.trim() || null,
      title: form.title.trim(),
      description: form.description.trim() || null,
      publisher: form.publisher.trim() || null,
      publishYear: form.publishYear ? Number(form.publishYear) : null,
      quantity: qty,
      availableQuantity: avail,
      authorId: Number(form.authorId),
      categoryId: Number(form.categoryId),
    });
  }

  return (
    <form className="form-stack" onSubmit={handleSubmit}>
      {localError && <div className="alert-banner alert-banner--error">{localError}</div>}

      <div className="form-grid-2">
        <div className="form-field">
          <label className="form-field__label" htmlFor="book-title">
            Tiêu đề sách *
          </label>
          <input
            id="book-title"
            className="control-input"
            value={form.title}
            onChange={(e) => handleChange('title', e.target.value)}
            required
          />
        </div>
        <div className="form-field">
          <label className="form-field__label" htmlFor="book-isbn">
            Mã ISBN
          </label>
          <input
            id="book-isbn"
            className="control-input mono"
            value={form.isbn}
            onChange={(e) => handleChange('isbn', e.target.value)}
            placeholder="978-6049500114"
          />
        </div>
      </div>

      <div className="form-grid-2">
        <div className="form-field">
          <label className="form-field__label" htmlFor="book-author">
            Tác giả *
          </label>
          <select
            id="book-author"
            className="control-select"
            value={form.authorId}
            onChange={(e) => handleChange('authorId', e.target.value)}
            required
          >
            <option value="">Chọn tác giả</option>
            {authors.map((a) => (
              <option key={a.id} value={a.id}>
                {a.name}
              </option>
            ))}
          </select>
        </div>

        <div className="form-field">
          <label className="form-field__label" htmlFor="book-category">
            Thể loại *
          </label>
          <select
            id="book-category"
            className="control-select"
            value={form.categoryId}
            onChange={(e) => handleChange('categoryId', e.target.value)}
            required
          >
            <option value="">Chọn thể loại</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div className="form-grid-2">
        <div className="form-field">
          <label className="form-field__label" htmlFor="book-publisher">
            Nhà xuất bản
          </label>
          <input
            id="book-publisher"
            className="control-input"
            value={form.publisher}
            onChange={(e) => handleChange('publisher', e.target.value)}
            placeholder="NXB Bách Khoa Hà Nội"
          />
        </div>
        <div className="form-field">
          <label className="form-field__label" htmlFor="book-year">
            Năm xuất bản
          </label>
          <input
            id="book-year"
            type="number"
            min="0"
            className="control-input mono"
            value={form.publishYear}
            onChange={(e) => handleChange('publishYear', e.target.value)}
          />
        </div>
      </div>

      <div className="form-grid-2">
        <div className="form-field">
          <label className="form-field__label" htmlFor="book-qty">
            Tổng số bản *
          </label>
          <input
            id="book-qty"
            type="number"
            min="0"
            className="control-input mono"
            value={form.quantity}
            onChange={(e) => handleChange('quantity', e.target.value)}
            required
          />
        </div>
        <div className="form-field">
          <label className="form-field__label" htmlFor="book-avail">
            Số bản hiện còn *
          </label>
          <input
            id="book-avail"
            type="number"
            min="0"
            className="control-input mono"
            value={form.availableQuantity}
            onChange={(e) => handleChange('availableQuantity', e.target.value)}
            required
          />
        </div>
      </div>

      <div className="form-field">
        <label className="form-field__label" htmlFor="book-cover">
          Đường dẫn ảnh bìa (URL hoặc /covers/...)
        </label>
        <input
          id="book-cover"
          className="control-input mono"
          value={form.coverUrl}
          onChange={(e) => handleChange('coverUrl', e.target.value)}
          placeholder="/covers/hust-ctdl.jpg"
        />
      </div>

      <div className="form-field">
        <label className="form-field__label" htmlFor="book-desc">
          Mô tả tài liệu
        </label>
        <textarea
          id="book-desc"
          className="control-textarea"
          value={form.description}
          onChange={(e) => handleChange('description', e.target.value)}
        />
      </div>

      <div className="form-actions">
        <Button variant="secondary" onClick={onCancel}>
          Hủy
        </Button>
        <Button type="submit" variant="primary" loading={saving}>
          {initialData ? 'Lưu thay đổi' : 'Thêm đầu sách'}
        </Button>
      </div>
    </form>
  );
}

export default BookForm;
