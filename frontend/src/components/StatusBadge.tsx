import type { PaymentStatus } from '../types'

const LABELS: Record<PaymentStatus, string> = {
  CREATED: 'Created',
  INITIATED: 'Initiated',
  PENDING: 'Pending',
  SUCCESS: 'Success',
  FAILED: 'Failed',
}

export function StatusBadge({ status }: { status: PaymentStatus }) {
  return <span className={`badge badge--${status.toLowerCase()}`}>{LABELS[status] ?? status}</span>
}
