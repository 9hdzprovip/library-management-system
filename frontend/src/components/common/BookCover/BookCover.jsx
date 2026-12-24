import { useState } from 'react';
import './BookCover.css';

const FALLBACK_SPINES = ['#0F1E2E', '#7F1D1D', '#1E3A5F', '#134E4A', '#1E293B', '#14532D'];

function BookCover({ book, size = 'md' }) {
  const [imgFailed, setImgFailed] = useState(false);
  const src = book?.coverUrl && !imgFailed ? book.coverUrl : null;
  const spineColor = FALLBACK_SPINES[Number(book?.id || 0) % FALLBACK_SPINES.length];

  return (
    <div className={`book-cover book-cover--${size}`} style={!src ? { backgroundColor: spineColor } : undefined}>
      {src ? (
        <img
          src={src}
          alt={`Bìa sách ${book?.title || ''}`}
          loading="lazy"
          onError={() => setImgFailed(true)}
        />
      ) : (
        <div className="book-cover__fallback">
          <span className="book-cover__spine" aria-hidden="true" />
          <div className="book-cover__meta">
            <span className="book-cover__pub">{book?.publisher || 'Bách Khoa'}</span>
            <strong className="book-cover__title">{book?.title || 'Tài liệu'}</strong>
            <span className="book-cover__author">{book?.authorName || ''}</span>
          </div>
        </div>
      )}
    </div>
  );
}

export default BookCover;
