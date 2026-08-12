import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { paymentApi } from '../api/endpoints'
import { extractApiError } from '../api/client'
import { useToast } from '../components/Toast'
import type { Payment } from '../types'

export default function CreatePaymentPage() {
  const { success, error: toastError } = useToast()
  const navigate = useNavigate()

  const [amount, setAmount] = useState('')
  const [currency, setCurrency] = useState('INR')
  const [customerName, setCustomerName] = useState('')
  const [customerEmail, setCustomerEmail] = useState('')
  const [customerMobile, setCustomerMobile] = useState('')
  const [description, setDescription] = useState('')
  const [busy, setBusy] = useState(false)
  const [created, setCreated] = useState<Payment | null>(null)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true)
    try {
      const payment = await paymentApi.create({
        amount: Number(amount),
        currency,
        customerName,
        customerEmail: customerEmail || undefined,
        customerMobile: customerMobile || undefined,
        description: description || undefined,
      })
      setCreated(payment)
      success('Payment request created')
    } catch (err) {
      toastError(extractApiError(err))
    } finally {
      setBusy(false)
    }
  }

  const copyLink = async () => {
    if (!created) return
    try {
      await navigator.clipboard.writeText(created.paymentUrl)
      success('Payment link copied')
    } catch {
      toastError('Could not copy link')
    }
  }

  if (created) {
    return (
      <div className="page">
        <div className="page__header">
          <h1 className="page__title">Payment created</h1>
        </div>
        <div className="card card--center">
          <div className="success-check" aria-hidden="true">
            ✓
          </div>
          <h2 className="card__title card__title--center">Your payment link is ready</h2>
          <p className="card__subtitle">
            Share this link with your customer. It opens a secure page where they can pay.
          </p>
          <div className="link-box">
            <code>{created.paymentUrl}</code>
          </div>
          <div className="created-summary">
            <div>
              <span className="created-summary__label">Reference</span>
              <span className="mono">{created.paymentReference}</span>
            </div>
            <div>
              <span className="created-summary__label">Amount</span>
              <span>
                {created.currency} {Number(created.amount).toFixed(2)}
              </span>
            </div>
          </div>
          <div className="modal__actions modal__actions--center">
            <button className="btn btn--primary" onClick={() => void copyLink()}>
              Copy link
            </button>
            <button className="btn btn--ghost" onClick={() => navigate(`/payments/${created.id}`)}>
              View details
            </button>
          </div>
        </div>
      </div>
    )
  }

  return (
    <div className="page page--narrow">
      <div className="page__header">
        <div>
          <h1 className="page__title">Create Payment</h1>
          <p className="page__subtitle">Generate a payment request and shareable link.</p>
        </div>
      </div>

      <div className="card">
        <form onSubmit={handleSubmit} className="form" noValidate>
          <div className="form-grid">
            <label className="field">
              <span className="field__label">Amount</span>
              <input
                type="number"
                step="0.01"
                min="0.01"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                placeholder="1500.00"
                required
              />
            </label>
            <label className="field">
              <span className="field__label">Currency</span>
              <select value={currency} onChange={(e) => setCurrency(e.target.value)}>
                <option value="INR">INR — Indian Rupee</option>
                <option value="USD">USD — US Dollar</option>
                <option value="EUR">EUR — Euro</option>
                <option value="GBP">GBP — British Pound</option>
                <option value="AED">AED — UAE Dirham</option>
              </select>
            </label>
            <label className="field">
              <span className="field__label">Customer name</span>
              <input type="text" value={customerName} onChange={(e) => setCustomerName(e.target.value)} placeholder="Rajesh" required />
            </label>
            <label className="field">
              <span className="field__label">Customer email</span>
              <input type="email" value={customerEmail} onChange={(e) => setCustomerEmail(e.target.value)} placeholder="rajesh@example.com" />
            </label>
            <label className="field">
              <span className="field__label">Customer mobile</span>
              <input type="tel" value={customerMobile} onChange={(e) => setCustomerMobile(e.target.value)} placeholder="9876543210" />
            </label>
            <label className="field">
              <span className="field__label">Description</span>
              <input type="text" value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Laptop Repair" />
            </label>
          </div>
          <div className="modal__actions">
            <Link to="/payments" className="btn btn--ghost">
              Cancel
            </Link>
            <button className="btn btn--primary" type="submit" disabled={busy}>
              {busy ? 'Creating…' : 'Create payment link'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
