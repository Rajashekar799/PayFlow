import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import { extractApiError } from '../api/client'

export default function RegisterPage() {
  const { register } = useAuth()
  const { error } = useToast()
  const navigate = useNavigate()

  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [mobile, setMobile] = useState('')
  const [businessName, setBusinessName] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [busy, setBusy] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setFormError(null)
    if (password !== confirmPassword) {
      setFormError('Passwords do not match.')
      return
    }
    setBusy(true)
    try {
      await register({ name, email, mobile, password, businessName })
      navigate('/dashboard', { replace: true })
    } catch (err) {
      error(extractApiError(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="auth-shell">
      <div className="auth-card auth-card--wide">
        <div className="auth-brand">
          <span className="auth-brand__logo">P</span>
          <span className="auth-brand__name">PayFlow</span>
        </div>
        <h1 className="auth-card__title">Create your account</h1>
        <p className="auth-card__subtitle">Start collecting payments in minutes.</p>

        <form onSubmit={handleSubmit} className="form" noValidate>
          {formError && <div className="form-error">{formError}</div>}
          <div className="form-grid">
            <label className="field">
              <span className="field__label">Full name</span>
              <input type="text" value={name} onChange={(e) => setName(e.target.value)} placeholder="Rajesh Kumar" required />
            </label>
            <label className="field">
              <span className="field__label">Business name</span>
              <input type="text" value={businessName} onChange={(e) => setBusinessName(e.target.value)} placeholder="ABC Services" required />
            </label>
            <label className="field">
              <span className="field__label">Email</span>
              <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="you@company.com" required autoComplete="email" />
            </label>
            <label className="field">
              <span className="field__label">Mobile</span>
              <input type="tel" value={mobile} onChange={(e) => setMobile(e.target.value)} placeholder="+919876543210" required />
            </label>
            <label className="field">
              <span className="field__label">Password</span>
              <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Min 8 characters" required autoComplete="new-password" />
            </label>
            <label className="field">
              <span className="field__label">Confirm password</span>
              <input type="password" value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} placeholder="Re-enter password" required autoComplete="new-password" />
            </label>
          </div>
          <button className="btn btn--primary btn--block" type="submit" disabled={busy}>
            {busy ? 'Creating account…' : 'Create account'}
          </button>
        </form>

        <p className="auth-card__footer">
          Already have an account? <Link to="/login">Sign in</Link>
        </p>
      </div>
    </div>
  )
}
