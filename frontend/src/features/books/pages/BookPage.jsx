import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { BookOpen, BookmarkPlus, LayoutGrid, List, Pencil, Plus, Trash2 } from 'lucide-react';
import authorApi from '../../../api/authorApi';
import bookApi from '../../../api/bookApi';
import borrowRecordApi from '../../../api/borrowRecordApi';
import categoryApi from '../../../api/categoryApi';
import reservationApi from '../../../api/reservationApi';
import BookCover from '../../../components/common/BookCover/BookCover';
import Button from '../../../components/common/Button/Button';
import Drawer from '../../../components/common/Drawer/Drawer';
import { EmptyState, TableSkeleton } from '../../../components/common/Feedback/Feedback';
import Modal from '../../../components/common/Modal/Modal';
import Pagination from '../../../components/common/Pagination/Pagination';
import { getSession, isAdminRole, isStaffRole } from '../../../utils/session';
import BookForm from '../components/BookForm';
import '../styles/book.css';

function AvailabilityMeter({ available, quantity }) {
  const safeQty = Math.max(1, Number(quantity || 0));
  const safeAvail = Math.max(0, Number(available || 0));
  const ratio = Math.min(100, Math.round((safeAvail / safeQty) * 100));
  const toneClass =
    safeAvail === 0
      ? 'availability-meter__fill--empty'
      : ratio <= 25
        ? 'availability-meter__fill--low'
        : '';

  return (
    <div className="availability-meter">
      <span className="availability-meter__text">
        {safeAvail} / {quantity ?? 0} bản
      </span>
      <div className="availability-meter__track">
        <div className={`availability-meter__fill ${toneClass}`} style={{ width: `${ratio}%` }} />
      </div>
    </div>
  );
}

function offsetDateString(days) {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return d.toISOString().slice(0, 10);
}

function defaultDueDateString() {
  return offsetDateString(14);
}

function BookPage() {
  const { role } = getSession();
  const isStaff = isStaffRole(role);
  const isAdmin = isAdminRole(role);

  const [booksPage, setBooksPage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [authors, setAuthors] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const [filters, setFilters] = useState({
    keyword: '',
    authorId: '',
    categoryId: '',
    availableOnly: false,
    sortBy: 'id',
    sortDir: 'asc',
    page: 0,
    size: 12,
  });

  const [viewMode, setViewMode] = useState(() => localStorage.getItem('bookViewMode') || 'grid');
  const [selectedBook, setSelectedBook] = useState(null);
  const [borrowDueDate, setBorrowDueDate] = useState(defaultDueDateString);
  const [minDueDate] = useState(() => offsetDateString(0));
  const [maxDueDate] = useState(() => offsetDateString(30));
  const [borrowNotes, setBorrowNotes] = useState('');
  const [submittingAction, setSubmittingAction] = useState(false);

  const [isFormOpen, setIsFormOpen] = useState(false);
  const [editingBook, setEditingBook] = useState(null);

  const loadBooks = useCallback(async (query = filters) => {
    try {
      setLoading(true);
      setError('');
      const params = {
        page: query.page,
        size: query.size,
        sortBy: query.sortBy,
        sortDir: query.sortDir,
      };
      if (query.keyword.trim()) params.keyword = query.keyword.trim();
      if (query.authorId) params.authorId = query.authorId;
      if (query.categoryId) params.categoryId = query.categoryId;
      if (query.availableOnly) params.availableOnly = true;

      const data = await bookApi.getPaged(params);
      setBooksPage(data);
    } catch (err) {
      setError(err?.message || 'Không thể tải danh mục sách.');
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    Promise.all([authorApi.getAll(), categoryApi.getAll()])
      .then(([authorList, categoryList]) => {
        setAuthors(Array.isArray(authorList) ? authorList : []);
        setCategories(Array.isArray(categoryList) ? categoryList : []);
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    const timer = setTimeout(() => {
      loadBooks(filters);
    }, 180);
    return () => clearTimeout(timer);
  }, [filters, loadBooks]);

  function updateFilter(patch) {
    setFilters((prev) => ({ ...prev, ...patch, page: 0 }));
  }

  function handleViewSwitch(nextMode) {
    setViewMode(nextMode);
    localStorage.setItem('bookViewMode', nextMode);
  }

  function openDetail(book) {
    setSelectedBook(book);
    setBorrowDueDate(defaultDueDateString());
    setBorrowNotes('');
    setError('');
  }

  async function handleRequestBorrow(book) {
    try {
      setSubmittingAction(true);
      setError('');
      await borrowRecordApi.requestBorrow({
        bookId: book.id,
        dueDate: borrowDueDate || undefined,
        notes: borrowNotes.trim() || undefined,
      });
      setFeedback(`Đã gửi yêu cầu mượn "${book.title}". Vui lòng chờ thủ thư duyệt.`);
      setSelectedBook(null);
      window.dispatchEvent(new Event('notifications_updated'));
      await loadBooks(filters);
    } catch (err) {
      setError(err?.message || 'Không thể gửi yêu cầu mượn sách.');
    } finally {
      setSubmittingAction(false);
    }
  }

  async function handleReserveBook(book) {
    try {
      setSubmittingAction(true);
      setError('');
      const res = await reservationApi.create(book.id);
      setFeedback(`Đã xếp hàng giữ chỗ "${book.title}" (Vị trí #${res.queuePosition || 1}).`);
      setSelectedBook(null);
      await loadBooks(filters);
    } catch (err) {
      setError(err?.message || 'Không thể đặt giữ chỗ sách.');
    } finally {
      setSubmittingAction(false);
    }
  }

  async function handleSaveBook(payload) {
    try {
      setSubmittingAction(true);
      setError('');
      if (editingBook) {
        await bookApi.update(editingBook.id, payload);
        setFeedback(`Đã cập nhật "${payload.title}".`);
      } else {
        await bookApi.create(payload);
        setFeedback(`Đã thêm đầu sách "${payload.title}".`);
      }
      setIsFormOpen(false);
      setEditingBook(null);
      await loadBooks(filters);
    } catch (err) {
      setError(err?.message || 'Không thể lưu thông tin sách.');
    } finally {
      setSubmittingAction(false);
    }
  }

  async function handleDeleteBook(book) {
    if (!window.confirm(`Xóa đầu sách "${book.title}" khỏi danh mục?`)) return;
    try {
      setError('');
      await bookApi.delete(book.id);
      setFeedback(`Đã xóa "${book.title}".`);
      await loadBooks(filters);
    } catch (err) {
      setError(err?.message || 'Không thể xóa sách (có thể đang được tham chiếu trong phiếu mượn).');
    }
  }

  const books = booksPage.content || [];

  return (
    <section className="page-shell">
      <header className="page-header">
        <div>
          <h1 className="page-header__title">Danh mục tài liệu &amp; Giáo trình</h1>
          <p className="page-header__subtitle">
            Tra cứu theo tên sách, ISBN, tác giả, thể loại hoặc tình trạng sẵn sàng trên kệ Thư viện Bách Khoa.
          </p>
        </div>

        <div className="page-header__actions">
          <div className="view-toggle" role="group" aria-label="Chế độ hiển thị">
            <button
              type="button"
              className={`view-toggle__btn ${viewMode === 'grid' ? 'view-toggle__btn--active' : ''}`}
              onClick={() => handleViewSwitch('grid')}
              title="Xem dạng bìa lưới"
              aria-label="Dạng lưới"
            >
              <LayoutGrid size={16} />
            </button>
            <button
              type="button"
              className={`view-toggle__btn ${viewMode === 'table' ? 'view-toggle__btn--active' : ''}`}
              onClick={() => handleViewSwitch('table')}
              title="Xem dạng bảng"
              aria-label="Dạng bảng"
            >
              <List size={16} />
            </button>
          </div>

          {isStaff && (
            <Button
              variant="primary"
              onClick={() => {
                setEditingBook(null);
                setIsFormOpen(true);
              }}
            >
              <Plus size={16} />
              <span>Thêm đầu sách</span>
            </Button>
          )}
        </div>
      </header>

      <div className="filter-bar">
        <div className="filter-bar__field filter-bar__field--grow">
          <label className="filter-bar__label" htmlFor="filter-keyword">
            Tìm kiếm (Tên sách, ISBN, NXB, Tác giả)
          </label>
          <input
            id="filter-keyword"
            className="control-input"
            placeholder="Nhập từ khóa hoặc ISBN..."
            value={filters.keyword}
            onChange={(e) => updateFilter({ keyword: e.target.value })}
          />
        </div>

        <div className="filter-bar__field">
          <label className="filter-bar__label" htmlFor="filter-author">
            Tác giả
          </label>
          <select
            id="filter-author"
            className="control-select"
            value={filters.authorId}
            onChange={(e) => updateFilter({ authorId: e.target.value })}
          >
            <option value="">Tất cả tác giả</option>
            {authors.map((a) => (
              <option key={a.id} value={a.id}>
                {a.name}
              </option>
            ))}
          </select>
        </div>

        <div className="filter-bar__field">
          <label className="filter-bar__label" htmlFor="filter-category">
            Thể loại
          </label>
          <select
            id="filter-category"
            className="control-select"
            value={filters.categoryId}
            onChange={(e) => updateFilter({ categoryId: e.target.value })}
          >
            <option value="">Tất cả thể loại</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </div>

        <div className="filter-bar__field">
          <label className="filter-bar__label" htmlFor="filter-sort">
            Sắp xếp
          </label>
          <select
            id="filter-sort"
            className="control-select"
            value={`${filters.sortBy}:${filters.sortDir}`}
            onChange={(e) => {
              const [sortBy, sortDir] = e.target.value.split(':');
              updateFilter({ sortBy, sortDir });
            }}
          >
            <option value="id:asc">Mặc định</option>
            <option value="title:asc">Tiêu đề A → Z</option>
            <option value="publishYear:desc">Năm xuất bản mới nhất</option>
            <option value="availableQuantity:desc">Còn nhiều bản nhất</option>
          </select>
        </div>

        <label className="checkbox-filter">
          <input
            type="checkbox"
            checked={filters.availableOnly}
            onChange={(e) => updateFilter({ availableOnly: e.target.checked })}
          />
          <span>Chỉ hiện còn bản</span>
        </label>
      </div>

      {feedback && (
        <div className="alert-banner alert-banner--success">
          <span>{feedback}</span>
          <Button size="sm" variant="ghost" onClick={() => setFeedback('')}>
            Đóng
          </Button>
        </div>
      )}
      {error && !isFormOpen && !selectedBook && (
        <div className="alert-banner alert-banner--error">{error}</div>
      )}

      {loading ? (
        <TableSkeleton rows={6} columns={5} />
      ) : books.length === 0 ? (
        <EmptyState
          icon={BookOpen}
          title="Không tìm thấy đầu sách phù hợp"
          description="Thử xóa bớt bộ lọc tìm kiếm hoặc kiểm tra lại từ khóa ISBN / tên tài liệu."
          action={
            <Button
              variant="secondary"
              onClick={() =>
                setFilters({
                  keyword: '',
                  authorId: '',
                  categoryId: '',
                  availableOnly: false,
                  sortBy: 'id',
                  sortDir: 'asc',
                  page: 0,
                  size: 12,
                })
              }
            >
              Đặt lại bộ lọc
            </Button>
          }
        />
      ) : viewMode === 'grid' ? (
        <div className="book-grid">
          {books.map((book) => (
            <article key={book.id} className="book-item">
              <div className="book-item__top">
                <button
                  type="button"
                  className="book-item__cover-btn"
                  onClick={() => openDetail(book)}
                  aria-label={`Xem chi tiết ${book.title}`}
                >
                  <BookCover book={book} size="md" />
                </button>
                <div className="book-item__info">
                  {book.isbn && <span className="book-item__isbn mono">ISBN {book.isbn}</span>}
                  <button
                    type="button"
                    className="book-item__title"
                    onClick={() => openDetail(book)}
                  >
                    {book.title}
                  </button>
                  <span className="book-item__author">{book.authorName || 'Chưa rõ tác giả'}</span>
                  <div className="book-item__meta">
                    <span className="book-item__cat">{book.categoryName}</span>
                    {book.publishYear && <span className="book-item__year mono">{book.publishYear}</span>}
                  </div>
                </div>
              </div>

              <div className="book-item__foot">
                <AvailabilityMeter available={book.availableQuantity} quantity={book.quantity} />
                <div className="book-item__actions">
                  {isStaff ? (
                    <Button size="sm" variant="secondary" onClick={() => openDetail(book)}>
                      Chi tiết
                    </Button>
                  ) : book.availableQuantity > 0 ? (
                    <Button size="sm" variant="primary" onClick={() => openDetail(book)}>
                      Mượn sách
                    </Button>
                  ) : (
                    <Button size="sm" variant="brass" onClick={() => openDetail(book)}>
                      Đặt giữ chỗ
                    </Button>
                  )}
                  {isStaff && (
                    <Button
                      size="sm"
                      variant="ghost"
                      title="Sửa đầu sách"
                      onClick={() => {
                        setEditingBook(book);
                        setIsFormOpen(true);
                      }}
                    >
                      <Pencil size={14} />
                    </Button>
                  )}
                  {isAdmin && (
                    <Button
                      size="sm"
                      variant="ghost"
                      title="Xóa đầu sách"
                      onClick={() => handleDeleteBook(book)}
                    >
                      <Trash2 size={14} />
                    </Button>
                  )}
                </div>
              </div>
            </article>
          ))}
        </div>
      ) : (
        <div className="data-table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Tài liệu</th>
                <th>ISBN</th>
                <th>Tác giả</th>
                <th>Thể loại</th>
                <th>Tồn kho</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {books.map((book) => (
                <tr key={book.id}>
                  <td>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                      <BookCover book={book} size="xs" />
                      <div>
                        <button
                          type="button"
                          className="book-item__title"
                          style={{ fontSize: '0.92rem' }}
                          onClick={() => openDetail(book)}
                        >
                          {book.title}
                        </button>
                        <span className="text-muted" style={{ fontSize: '0.78rem' }}>
                          {book.publisher || '—'} {book.publishYear ? `(${book.publishYear})` : ''}
                        </span>
                      </div>
                    </div>
                  </td>
                  <td className="mono">{book.isbn || '—'}</td>
                  <td>{book.authorName}</td>
                  <td>
                    <span className="book-item__cat">{book.categoryName}</span>
                  </td>
                  <td>
                    <AvailabilityMeter available={book.availableQuantity} quantity={book.quantity} />
                  </td>
                  <td>
                    <div className="data-table__actions">
                      {isStaff ? (
                        <Button size="sm" variant="secondary" onClick={() => openDetail(book)}>
                          Chi tiết
                        </Button>
                      ) : (
                        <Button
                          size="sm"
                          variant={book.availableQuantity > 0 ? 'primary' : 'brass'}
                          onClick={() => openDetail(book)}
                        >
                          {book.availableQuantity > 0 ? 'Yêu cầu mượn' : 'Đặt giữ chỗ'}
                        </Button>
                      )}
                      {isStaff && (
                        <Button
                          size="sm"
                          variant="secondary"
                          onClick={() => {
                            setEditingBook(book);
                            setIsFormOpen(true);
                          }}
                        >
                          Sửa
                        </Button>
                      )}
                      {isAdmin && (
                        <Button size="sm" variant="danger" onClick={() => handleDeleteBook(book)}>
                          Xóa
                        </Button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Pagination
        page={booksPage.page}
        totalPages={booksPage.totalPages}
        totalElements={booksPage.totalElements}
        onPageChange={(nextPage) => setFilters((prev) => ({ ...prev, page: nextPage }))}
      />

      <Drawer
        isOpen={!!selectedBook}
        title={selectedBook?.title || 'Chi tiết tài liệu'}
        subtitle={selectedBook?.isbn ? `ISBN ${selectedBook.isbn}` : undefined}
        onClose={() => setSelectedBook(null)}
      >
        {selectedBook && (
          <div className="book-drawer">
            <div className="book-drawer__hero">
              <BookCover book={selectedBook} size="lg" />
              <div className="book-drawer__headline">
                <span className="book-item__cat" style={{ alignSelf: 'flex-start' }}>
                  {selectedBook.categoryName}
                </span>
                <h3>{selectedBook.title}</h3>
                <span className="text-secondary">{selectedBook.authorName}</span>
                <AvailabilityMeter
                  available={selectedBook.availableQuantity}
                  quantity={selectedBook.quantity}
                />
              </div>
            </div>

            {error && <div className="alert-banner alert-banner--error">{error}</div>}

            <dl className="book-drawer__facts">
              <div>
                <dt>Nhà xuất bản</dt>
                <dd>{selectedBook.publisher || '—'}</dd>
              </div>
              <div>
                <dt>Năm xuất bản</dt>
                <dd className="mono">{selectedBook.publishYear || '—'}</dd>
              </div>
              <div>
                <dt>Mã ISBN</dt>
                <dd className="mono">{selectedBook.isbn || '—'}</dd>
              </div>
              <div>
                <dt>Số bản sẵn sàng</dt>
                <dd className="mono">
                  {selectedBook.availableQuantity} / {selectedBook.quantity}
                </dd>
              </div>
            </dl>

            {selectedBook.description && (
              <div className="book-drawer__desc">
                <h4>Giới thiệu tài liệu</h4>
                <p>{selectedBook.description}</p>
              </div>
            )}

            <div className="book-drawer__borrow">
              {isStaff ? (
                <>
                  <h4>Thao tác quản trị &amp; lưu thông</h4>
                  <p className="text-secondary" style={{ fontSize: '0.88rem' }}>
                    Để xuất sách cho độc giả tại quầy, vui lòng sử dụng chức năng tạo phiếu mượn trong trang Quản lý mượn trả.
                  </p>
                  <div className="data-table__actions" style={{ flexWrap: 'wrap' }}>
                    <Link to="/borrow-records">
                      <Button variant="primary" size="md">
                        <BookOpen size={16} />
                        <span>Đi tới Quản lý mượn trả</span>
                      </Button>
                    </Link>
                    <Button
                      variant="secondary"
                      size="md"
                      onClick={() => {
                        setEditingBook(selectedBook);
                        setSelectedBook(null);
                        setIsFormOpen(true);
                      }}
                    >
                      <Pencil size={15} />
                      <span>Chỉnh sửa tài liệu</span>
                    </Button>
                  </div>
                </>
              ) : selectedBook.availableQuantity > 0 ? (
                <>
                  <h4>Gửi yêu cầu mượn trực tuyến</h4>
                  <div className="form-field">
                    <label className="form-field__label" htmlFor="req-due-date">
                      Ngày hẹn trả dự kiến (tối đa 30 ngày)
                    </label>
                    <input
                      id="req-due-date"
                      type="date"
                      className="control-input mono"
                      value={borrowDueDate}
                      min={minDueDate}
                      max={maxDueDate}
                      onChange={(e) => setBorrowDueDate(e.target.value)}
                    />
                  </div>
                  <div className="form-field">
                    <label className="form-field__label" htmlFor="req-notes">
                      Ghi chú cho thủ thư (tùy chọn)
                    </label>
                    <input
                      id="req-notes"
                      className="control-input"
                      value={borrowNotes}
                      onChange={(e) => setBorrowNotes(e.target.value)}
                      placeholder="Ví dụ: Mượn phục vụ đồ án môn học"
                    />
                  </div>
                  <Button
                    variant="primary"
                    size="lg"
                    loading={submittingAction}
                    onClick={() => handleRequestBorrow(selectedBook)}
                  >
                    <BookOpen size={17} />
                    <span>Gửi yêu cầu mượn sách</span>
                  </Button>
                </>
              ) : (
                <>
                  <h4>Sách hiện đã mượn hết trên kệ</h4>
                  <p className="text-secondary" style={{ fontSize: '0.88rem' }}>
                    Bạn có thể đăng ký hàng đợi FIFO. Khi có bạn đọc trả sách, hệ thống sẽ tự động giữ
                    bản cho bạn trong 48 giờ và gửi thông báo.
                  </p>
                  <Button
                    variant="brass"
                    size="lg"
                    loading={submittingAction}
                    onClick={() => handleReserveBook(selectedBook)}
                  >
                    <BookmarkPlus size={17} />
                    <span>Đặt giữ chỗ vào hàng đợi</span>
                  </Button>
                </>
              )}
            </div>
          </div>
        )}
      </Drawer>

      <Modal
        isOpen={isFormOpen}
        title={editingBook ? 'Cập nhật đầu sách' : 'Thêm đầu sách mới'}
        maxWidth={640}
        onClose={() => {
          setIsFormOpen(false);
          setEditingBook(null);
        }}
      >
        {error && <div className="alert-banner alert-banner--error" style={{ marginBottom: 14 }}>{error}</div>}
        <BookForm
          key={editingBook?.id ?? 'new'}
          initialData={editingBook}
          authors={authors}
          categories={categories}
          saving={submittingAction}
          onCancel={() => {
            setIsFormOpen(false);
            setEditingBook(null);
          }}
          onSave={handleSaveBook}
        />
      </Modal>
    </section>
  );
}

export default BookPage;
