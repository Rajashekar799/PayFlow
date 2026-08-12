import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { paymentApi } from '../api/endpoints'
import { extractApiError } from '../api/client'
import { useToast } from '../components/Toast'
import { StatusBadge } from '../components/StatusBadge'
import { Pagination } from '../components/Overlay'
import { PageLoader, ErrorState, EmptyState } from '../components/Feedback'
import { formatMoney, formatDateTime } from '../utils/format'
import type { Payment, PageResponse } from '../types'

const STATUS_OPTIONS: Array<{ value: string; label: string }> = [
  { value: '', label: 'All statuses' },
  { value: 'CREATED', label: 'Created' },
  { value: 'INITIATED', label: 'Initiated' },
  { value: 'PENDING', label: 'Pending' },
  { value: 'SUCCESS', label: 'Success' },
  { value: 'FAILED', label: 'Failed' },
]

export default function PaymentsPage() {
  const { success, error: toastError } = useToast()
  const [page, setPage] = useState(0)
  const [status, setStatus] = useState('')
  const [data, setData] = useState<PageResponse<Payment> | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)

  const load = useCallback(
    async (targetPage: number, targetStatus: string) => {
      setLoading(true)
      setLoadError(null)
      try {
        setData(await paymentApi.listTransactions({ page: targetPage, size: 10, status: targetStatus || undefined }))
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
    void load(0, '')
  }, [load])

  const changePage = (p: number) => {
    setPage(p)
    void load(p, status)
  }

  const changeStatus = (s: string) => {
    setStatus(s)
    setPage(0)
    void load(0, s)
  }

  const copyLink = async (paymentUrl: string) => {
    try {
      await navigator.clipboard.writeText(paymentUrl)
      success('Payment link copied to clipboard')
    } catch {
      toastError('Could not copy link')
    }
  }

  if (loading && !data) return <PageLoader label="Loading payments…" />
  if (loadError && !data) return <ErrorState message={loadError} onRetry={() => void load(page, status)} />

  return (
    <div className="page">
      <div className="page__header">
        <div>
          <h1 className="page__title">Payments</h1>
          <p className="page__subtitle">Track all your payment requests and transactions.</p>
        </div>
        <Link to="/payments/create" className="btn btn--primary">
          ＋ New Payment
        </Link>
      </div>

      <div className="card">
        <div className="card__toolbar">
          <label className="field field--inline">
            <span className="field__label">Status</span>
            <select value={status} onChange={(e) => changeStatus(e.target.value)}>
              {STATUS_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
          </label>
        </div>

        {!data || data.content.length === 0 ? (
          <EmptyState
            title={status ? 'No payments match this filter' : 'No payments yet'}
            description={status ? 'Try a different status filter.' : 'Create your first payment request to get started.'}
            action={
              !status ? (
                <Link to="/payments/create" className="btn btn--primary btn--sm">
                  Create Payment
                </Link>
              ) : undefined
            }
          />
        ) : (
          <>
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
                    <th className="table__actions-col">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((tx) => (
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
                        <div className="row-actions">
                          <button className="btn btn--ghost btn--xs" onClick={() => void copyLink(tx.paymentUrl)}>
                            Copy link
                          </button>
                          <Link to={`/payments/${tx.id}`} className="btn btn--ghost btn--xs">
                            Details
                          </Link>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="card__footer">
              <Pagination page={page} totalPages={data.totalPages} totalElements={data.totalElements} onChange={changePage} />
            </div>
          </>
        )}
      </div>
    </div>
  )
}
