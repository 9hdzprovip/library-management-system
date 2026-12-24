import { useState } from 'react';
import Button from '../../../components/common/Button/Button';

function offsetDateString(days) {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return d.toISOString().slice(0, 10);
}

function defaultDueDate() {
  return offsetDateString(14);
}

function BorrowForm({ users, books, onSave, onCancel, saving }) {
  const [userId, setUserId] = useState(users[0]?.id ? String(users[0].id) : '');
  const [bookId, setBookId] = useState(() => {
    const firstAvail = books.find((b) => b.availableQuantity > 0);
    return firstAvail ? String(firstAvail.id) : '';
  });
  const [dueDate, setDueDate] = useState(defaultDueDate);
  const [minDueDate] = useState(() => offsetDateString(0));
  const [maxDueDate] = useState(() => offsetDateString(30));
  const [localError, setLocalError] = useState('');

  function handleSubmit(event) {
    event.preventDefault();
    if (!userId || !bookId || !dueDate) {
      setLocalError('Vui lòng chọn độc giả, sách và ngày hẹn trả.');
      return;
    }
    onSave({
      userId: Number(userId),
      bookId: Number(bookId),
      dueDate,
    });
  }

  return (
    <form className="form-stack" onSubmit={handleSubmit}>
      {localError && <div className="alert-banner alert-banner--error">{localError}</div>}

      <div className="form-field">
        <label className="form-field__label" htmlFor="borrow-user">
          Độc giả *
        </label>
        <select
          id="borrow-user"
          className="control-select"
          value={userId}
          onChange={(e) => setUserId(e.target.value)}
          required
        >
          <option value="">Chọn độc giả</option>
          {users.map((u) => (
            <option key={u.id} value={u.id}>
              {u.fullName} ({u.username})
            </option>
          ))}
        </select>
      </div>

      <div className="form-field">
        <label className="form-field__label" htmlFor="borrow-book">
          Tài liệu xuất kho *
        </label>
        <select
          id="borrow-book"
          className="control-select"
          value={bookId}
          onChange={(e) => setBookId(e.target.value)}
          required
        >
          <option value="">Chọn sách</option>
          {books.map((b) => (
            <option key={b.id} value={b.id} disabled={b.availableQuantity <= 0}>
              {b.title} (Còn {b.availableQuantity}/{b.quantity})
            </option>
          ))}
        </select>
      </div>

      <div className="form-field">
        <label className="form-field__label" htmlFor="borrow-due">
          Ngày hẹn trả *
        </label>
        <input
          id="borrow-due"
          type="date"
          className="control-input mono"
          value={dueDate}
          min={minDueDate}
          max={maxDueDate}
          onChange={(e) => setDueDate(e.target.value)}
          required
        />
      </div>

      <div className="form-actions">
        <Button variant="secondary" onClick={onCancel}>
          Hủy
        </Button>
        <Button type="submit" variant="primary" loading={saving}>
          Tạo phiếu mượn tại quầy
        </Button>
      </div>
    </form>
  );
}

export default BorrowForm;
