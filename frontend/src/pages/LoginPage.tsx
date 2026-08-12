import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import { extractApiError } from '../api/client'

export default function LoginPage() {
  const { login } = useAuth()
  const { error } = useToast()
  const navigate = useNavigate()
  const location = useLocation() as { state?: { from?: string } }

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true)
    try {
      const user = await login(email, password)
      navigate(user.role === 'ADMIN' ? '/admin' : (location.state?.from ?? '/dashboard'), { replace: true })
    } catch (err) {
      error(extractApiError(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="auth-shell">
      <div className="auth-card">
        <div className="auth-brand">
          <span className="auth-brand__logo">P</span>
          <span className="auth-brand__name">PayFlow</span>
        </div>
        <h1 className="auth-card__title">Welcome back</h1>
        <p className="auth-card__subtitle">Sign in to manage your payment requests.</p>

        <form onSubmit={handleSubmit} className="form" noValidate>
          <label className="field">
            <span className="field__label">Email</span>
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@company.com"
              required
              autoComplete="email"
            />
          </label>
          <label className="field">
            <span className="field__label">Password</span>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              required
              autoComplete="current-password"
            />
          </label>
          <button className="btn btn--primary btn--block" type="submit" disabled={busy}>
            {busy ? 'Signing in…' : 'Sign in'}
          </button>
        </form>

        <p className="auth-card__footer">
          New to PayFlow? <Link to="/register">Create an account</Link>
        </p>

        <div className="auth-card__hint">
          <strong>Demo accounts</strong>
          <div>
            Merchant — <code>merchant@payflow.dev</code> / <code>Password@123</code>
          </div>
          <div>
            Admin — <code>admin@payflow.dev</code> / <code>Admin@123</code>
          </div>
        </div>
      </div>
    </div>
  )
}
