import { ChevronLeft, ChevronRight } from 'lucide-react';
import Button from '../Button/Button';
import './Pagination.css';

function Pagination({ page, totalPages, totalElements, onPageChange }) {
  if (!totalPages || totalPages <= 1) {
    return (
      <div className="pagination-bar">
        <span className="pagination-bar__info num-sans">
          Tổng <strong className="num">{totalElements ?? 0}</strong> bản ghi
        </span>
      </div>
    );
  }

  return (
    <div className="pagination-bar">
      <span className="pagination-bar__info num-sans">
        Trang <strong className="num">{page + 1}</strong> / <span className="num">{totalPages}</span> ·{' '}
        <strong className="num">{totalElements}</strong> bản ghi
      </span>
      <div className="pagination-bar__controls">
        <Button
          size="sm"
          variant="secondary"
          disabled={page <= 0}
          onClick={() => onPageChange(page - 1)}
        >
          <ChevronLeft size={15} />
          <span>Trước</span>
        </Button>
        <Button
          size="sm"
          variant="secondary"
          disabled={page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
        >
          <span>Sau</span>
          <ChevronRight size={15} />
        </Button>
      </div>
    </div>
  );
}

export default Pagination;
