import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { paymentApi } from '../api/endpoints'
import { extractApiError } from '../api/client'
import { useToast } from '../components/Toast'
import { StatusBadge } from '../components/StatusBadge'
import { PageLoader, ErrorState } from '../components/Feedback'
import { formatMoney, formatDateTime } from '../utils/format'
import type { Payment } from '../types'

export default function PaymentDetailPage() {
  const { id } = useParams<{ id: string }>()
  const { success, error: toastError } = useToast()
  const [payment, setPayment] = useState<Payment | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)

  const load = useCallback(async () => {
    if (!id) return
    setLoading(true)
    setLoadError(null)
    try {
      setPayment(await paymentApi.getTransaction(Number(id)))
    } catch (err) {
      setLoadError(extractApiError(err))
    } finally {
      setLoading(false)
    }
  }, [id])

  useEffect(() => {
    void load()
  }, [load])

  const copyLink = async () => {
    if (!payment) return
    try {
      await navigator.clipboard.writeText(payment.paymentUrl)
      success('Payment link copied')
    } catch {
      toastError('Could not copy link')
    }
  }

  if (loading) return <PageLoader label="Loading payment…" />
  if (loadError || !payment) return <ErrorState message={loadError ?? 'Payment not found'} onRetry={load} />

  const rows: Array<[string, string]> = [
    ['Reference', payment.paymentReference],
    ['Status', ''],
    ['Amount', formatMoney(payment.amount, payment.currency)],
    ['Customer', payment.customerName ?? '—'],
    ['Customer email', payment.customerEmail ?? '—'],
    ['Customer mobile', payment.customerMobile ?? '—'],
    ['Description', payment.description ?? '—'],
    ['Gateway transaction', payment.gatewayTransactionId ?? '—'],
    ['Payment method', payment.paymentMethod === 'UNKNOWN' ? '—' : payment.paymentMethod],
    ['Created', formatDateTime(payment.createdAt)],
    ['Updated', formatDateTime(payment.updatedAt)],
    ['Completed', formatDateTime(payment.completedAt)],
  ]

  return (
    <div className="page">
      <div className="page__header">
        <div>
          <Link to="/payments" className="back-link">
            ← Payments
          </Link>
          <h1 className="page__title">
            <span className="mono">{payment.paymentReference}</span>
          </h1>
        </div>
        <div className="page__actions">
          <button className="btn btn--secondary" onClick={() => void copyLink()}>
            Copy link
          </button>
          <a className="btn btn--primary" href={payment.paymentUrl} target="_blank" rel="noreferrer">
            Open payment page
          </a>
        </div>
      </div>

      <div className="detail-grid">
        <section className="card">
          <div className="card__header">
            <h2 className="card__title">Payment details</h2>
            <StatusBadge status={payment.status} />
          </div>
          <dl className="detail-list">
            {rows.map(([label, value]) =>
              label === 'Status' ? (
                <div key={label} className="detail-row">
                  <dt>{label}</dt>
                  <dd>
                    <StatusBadge status={payment.status} />
                  </dd>
                </div>
              ) : (
                <div key={label} className="detail-row">
                  <dt>{label}</dt>
                  <dd>{value}</dd>
                </div>
              ),
            )}
          </dl>
        </section>

        <section className="card">
          <div className="card__header">
            <h2 className="card__title">Payment link</h2>
          </div>
          <div className="link-box link-box--stack">
            <code>{payment.paymentUrl}</code>
          </div>
          <p className="card__subtitle">
            Customers can open this link to see the request and pay securely via the simulated gateway.
          </p>
        </section>
      </div>
    </div>
  )
}
