import { useEffect } from 'react';
import { X } from 'lucide-react';
import './Drawer.css';

function Drawer({ isOpen, title, subtitle, onClose, children }) {
  useEffect(() => {
    if (!isOpen) return undefined;
    const onKeyDown = (event) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  return (
    <div className="drawer-backdrop" onClick={onClose} role="presentation">
      <aside
        className="drawer-panel"
        role="dialog"
        aria-modal="true"
        aria-label={title}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="drawer-panel__header">
          <div>
            <h2 className="drawer-panel__title">{title}</h2>
            {subtitle && <p className="drawer-panel__subtitle">{subtitle}</p>}
          </div>
          <button
            type="button"
            className="modal-dialog__close"
            onClick={onClose}
            aria-label="Đóng chi tiết"
          >
            <X size={18} />
          </button>
        </div>
        <div className="drawer-panel__body">{children}</div>
      </aside>
    </div>
  );
}

export default Drawer;
