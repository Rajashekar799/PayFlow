import { useCallback, useEffect, useState } from 'react'
import { adminApi } from '../api/endpoints'
import { extractApiError } from '../api/client'
import { useToast } from '../components/Toast'
import { StatCard } from '../components/StatCard'
import { StatusBadge } from '../components/StatusBadge'
import { Pagination } from '../components/Overlay'
import { PageLoader, ErrorState } from '../components/Feedback'
import { formatMoney, formatDateTime } from '../utils/format'
import type { AdminStats, Merchant, PageResponse, Payment, PaymentStatus } from '../types'

const STATUS_OPTIONS: Array<{ value: string; label: string }> = [
  { value: '', label: 'All statuses' },
  { value: 'CREATED', label: 'Created' },
  { value: 'INITIATED', label: 'Initiated' },
  { value: 'PENDING', label: 'Pending' },
  { value: 'SUCCESS', label: 'Success' },
  { value: 'FAILED', label: 'Failed' },
]

export default function AdminPage() {
  const { error: toastError } = useToast()
  const [stats, setStats] = useState<AdminStats | null>(null)
  const [merchants, setMerchants] = useState<PageResponse<Merchant> | null>(null)
  const [transactions, setTransactions] = useState<PageResponse<Payment> | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [merchantPage, setMerchantPage] = useState(0)
  const [txPage, setTxPage] = useState(0)
  const [status, setStatus] = useState<PaymentStatus | ''>('')

  const loadAll = useCallback(
    async (mp: number, tp: number, st: PaymentStatus | '') => {
      setLoading(true)
      setLoadError(null)
      try {
        const [s, m, t] = await Promise.all([
          adminApi.stats(),
          adminApi.merchants(mp, 10),
          adminApi.transactions({ page: tp, size: 10, status: st || undefined }),
        ])
        setStats(s)
        setMerchants(m)
        setTransactions(t)
      } catch (err) {
        setLoadError(extractApiError(err))
        toastError(extractApiError(err))
      } finally {
        setLoading(false)
      }
    },
    [toastError],
  )

  useEffect(() => {
    void loadAll(0, 0, '')
  }, [loadAll])

  if (loading && !stats) return <PageLoader label="Loading admin panel…" />
  if (loadError && !stats) return <ErrorState message={loadError} onRetry={() => void loadAll(merchantPage, txPage, status)} />

  return (
    <div className="page">
      <div className="page__header">
        <div>
          <h1 className="page__title">Admin</h1>
          <p className="page__subtitle">System-level overview of merchants and payments.</p>
        </div>
      </div>

      {stats && (
        <div className="stat-grid">
          <StatCard label="Total Merchants" value={stats.totalMerchants.toLocaleString()} icon="◉" />
          <StatCard label="Total Transactions" value={stats.totalTransactions.toLocaleString()} icon="∑" />
          <StatCard label="Successful" value={stats.successfulPayments.toLocaleString()} icon="✓" tone="success" />
          <StatCard label="Pending" value={stats.pendingPayments.toLocaleString()} icon="◷" tone="warning" />
          <StatCard label="Failed" value={stats.failedPayments.toLocaleString()} icon="✕" tone="danger" />
          <StatCard label="Total Collected" value={formatMoney(stats.totalSuccessfulAmount)} icon="₹" tone="brand" />
        </div>
      )}

      <section className="card">
        <div className="card__header">
          <h2 className="card__title">Merchants</h2>
        </div>
        {merchants && merchants.content.length === 0 ? (
          <p className="card__subtitle">No merchants registered yet.</p>
        ) : (
          <>
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr>
                    <th>Business</th>
                    <th>Contact</th>
                    <th>Email</th>
                    <th>Status</th>
                    <th>Joined</th>
                  </tr>
                </thead>
                <tbody>
                  {merchants?.content.map((m) => (
                    <tr key={m.id}>
                      <td>{m.businessName}</td>
                      <td>{m.name}</td>
                      <td>{m.email}</td>
                      <td>
                        <span className={`badge badge--${m.status === 'ACTIVE' ? 'success' : 'failed'}`}>
                          {m.status}
                        </span>
                      </td>
                      <td>{formatDateTime(m.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {merchants && merchants.totalPages > 1 && (
              <div className="card__footer">
                <Pagination
                  page={merchantPage}
                  totalPages={merchants.totalPages}
                  totalElements={merchants.totalElements}
                  onChange={(p) => {
                    setMerchantPage(p)
                    void loadAll(p, txPage, status)
                  }}
                />
              </div>
            )}
          </>
        )}
      </section>

      <section className="card">
        <div className="card__header">
          <h2 className="card__title">All Transactions</h2>
          <label className="field field--inline">
            <select
              value={status}
              onChange={(e) => {
                const s = e.target.value as PaymentStatus | ''
                setStatus(s)
                setTxPage(0)
                void loadAll(merchantPage, 0, s)
              }}
            >
              {STATUS_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
          </label>
        </div>
        {transactions && transactions.content.length === 0 ? (
          <p className="card__subtitle">No transactions match.</p>
        ) : (
          <>
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr>
                    <th>Reference</th>
                    <th>Customer</th>
                    <th>Amount</th>
                    <th>Status</th>
                    <th>Created</th>
                  </tr>
                </thead>
                <tbody>
                  {transactions?.content.map((tx) => (
                    <tr key={tx.id}>
                      <td className="mono">{tx.paymentReference}</td>
                      <td>{tx.customerName ?? '—'}</td>
                      <td>{formatMoney(tx.amount, tx.currency)}</td>
                      <td>
                        <StatusBadge status={tx.status} />
                      </td>
                      <td>{formatDateTime(tx.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {transactions && transactions.totalPages > 1 && (
              <div className="card__footer">
                <Pagination
                  page={txPage}
                  totalPages={transactions.totalPages}
                  totalElements={transactions.totalElements}
                  onChange={(p) => {
                    setTxPage(p)
                    void loadAll(merchantPage, p, status)
                  }}
                />
              </div>
            )}
          </>
        )}
      </section>
    </div>
  )
}
