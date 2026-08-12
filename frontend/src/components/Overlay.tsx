import type { ReactNode } from 'react'

export function Pagination({
  page,
  totalPages,
  totalElements,
  onChange,
}: {
  page: number
  totalPages: number
  totalElements: number
  onChange: (page: number) => void
}) {
  if (totalPages <= 1) {
    return <div className="pagination__meta">Showing {totalElements} result{totalElements === 1 ? '' : 's'}</div>
  }
  return (
    <div className="pagination">
      <div className="pagination__meta">
        Page {page + 1} of {totalPages} · {totalElements} result{totalElements === 1 ? '' : 's'}
      </div>
      <div className="pagination__controls">
        <button className="btn btn--sm btn--ghost" disabled={page === 0} onClick={() => onChange(page - 1)}>
          ← Prev
        </button>
        <button className="btn btn--sm btn--ghost" disabled={page >= totalPages - 1} onClick={() => onChange(page + 1)}>
          Next →
        </button>
      </div>
    </div>
  )
}

export function Modal({
  open,
  onClose,
  title,
  children,
  width = 'md',
}: {
  open: boolean
  onClose: () => void
  title: string
  children: ReactNode
  width?: 'sm' | 'md' | 'lg'
}) {
  if (!open) return null
  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className={`modal modal--${width}`} role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()}>
        <div className="modal__header">
          <h3 className="modal__title">{title}</h3>
          <button className="modal__close" onClick={onClose} aria-label="Close">
            ×
          </button>
        </div>
        <div className="modal__body">{children}</div>
      </div>
    </div>
  )
}

export function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel = 'Confirm',
  danger = false,
  busy = false,
  onConfirm,
  onCancel,
}: {
  open: boolean
  title: string
  message: string
  confirmLabel?: string
  danger?: boolean
  busy?: boolean
  onConfirm: () => void
  onCancel: () => void
}) {
  return (
    <Modal open={open} onClose={onCancel} title={title} width="sm">
      <p className="confirm-dialog__message">{message}</p>
      <div className="modal__actions">
        <button className="btn btn--ghost" onClick={onCancel} disabled={busy}>
          Cancel
        </button>
        <button className={`btn ${danger ? 'btn--danger' : 'btn--primary'}`} onClick={onConfirm} disabled={busy}>
          {busy ? 'Please wait…' : confirmLabel}
        </button>
      </div>
    </Modal>
  )
}
