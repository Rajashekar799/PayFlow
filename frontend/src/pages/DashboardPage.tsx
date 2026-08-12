import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { paymentApi } from '../api/endpoints'
import { extractApiError } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import { StatCard } from '../components/StatCard'
import { StatusBadge } from '../components/StatusBadge'
import { PageLoader, ErrorState, EmptyState } from '../components/Feedback'
import { formatMoney, formatDateTime } from '../utils/format'
import type { DashboardStats } from '../types'

export default function DashboardPage() {
  const { user } = useAuth()
  const { error: toastError } = useToast()
  const [stats, setStats] = useState<DashboardStats | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)

  const load = useCallback(async () => {
    setLoading(true)
    setLoadError(null)
    try {
      setStats(await paymentApi.dashboard())
    } catch (err) {
      setLoadError(extractApiError(err))
      toastError(extractApiError(err))
    } finally {
      setLoading(false)
    }
  }, [toastError])

  useEffect(() => {
    void load()
  }, [load])

  if (loading) return <PageLoader label="Loading dashboard…" />
  if (loadError || !stats) return <ErrorState message={loadError ?? 'No data'} onRetry={load} />

  return (
    <div className="page">
      <div className="page__header">
        <div>
          <h1 className="page__title">Dashboard</h1>
          <p className="page__subtitle">
            Welcome back, {user?.name}. Here’s how your payments are performing.
          </p>
        </div>
      </div>

      <div className="stat-grid">
        <StatCard label="Total Transactions" value={stats.totalTransactions.toLocaleString()} icon="∑" />
        <StatCard label="Successful Payments" value={stats.successfulPayments.toLocaleString()} icon="✓" tone="success" />
        <StatCard label="Pending Payments" value={stats.pendingPayments.toLocaleString()} icon="◷" tone="warning" />
        <StatCard label="Failed Payments" value={stats.failedPayments.toLocaleString()} icon="✕" tone="danger" />
        <StatCard label="Total Successful Amount" value={formatMoney(stats.totalSuccessfulAmount)} icon="₹" tone="brand" />
        <StatCard
          label="Today’s Collections"
          value={formatMoney(stats.todayCollections)}
          sub={`${stats.todaySuccessCount} payment${stats.todaySuccessCount === 1 ? '' : 's'} today`}
          icon="☀"
          tone="brand"
        />
      </div>

      <section className="card">
        <div className="card__header">
          <h2 className="card__title">Recent Transactions</h2>
          <Link to="/payments" className="btn btn--ghost btn--sm">
            View all
          </Link>
        </div>
        {stats.recentTransactions.length === 0 ? (
          <EmptyState
            title="No transactions yet"
            description="Create your first payment request to generate a shareable link."
            action={
              <Link to="/payments/create" className="btn btn--primary btn--sm">
                Create Payment
              </Link>
            }
          />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Reference</th>
                  <th>Customer</th>
                  <th>Description</th>
                  <th>Amount</th>
                  <th>Status</th>
                  <th>Created</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {stats.recentTransactions.map((tx) => (
                  <tr key={tx.id}>
                    <td>
                      <Link to={`/payments/${tx.id}`} className="mono">
                        {tx.paymentReference}
                      </Link>
                    </td>
                    <td>{tx.customerName ?? '—'}</td>
                    <td className="truncate">{tx.description ?? '—'}</td>
                    <td>{formatMoney(tx.amount, tx.currency)}</td>
                    <td>
                      <StatusBadge status={tx.status} />
                    </td>
                    <td>{formatDateTime(tx.createdAt)}</td>
                    <td>
                      <Link to={`/payments/${tx.id}`} className="btn btn--ghost btn--xs">
                        Details
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  )
}
