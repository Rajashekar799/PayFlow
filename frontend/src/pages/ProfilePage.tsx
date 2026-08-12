import { useAuth } from '../auth/AuthContext'
import { initials } from '../utils/format'

export default function ProfilePage() {
  const { user } = useAuth()

  if (!user) return null

  const rows: Array<[string, string]> = [
    ['Name', user.name],
    ['Business name', user.businessName ?? '—'],
    ['Email', user.email],
    ['Mobile', user.mobile],
    ['Role', user.role],
    ['Status', user.status],
  ]

  return (
    <div className="page page--narrow">
      <div className="page__header">
        <h1 className="page__title">Profile</h1>
        <p className="page__subtitle">Your account information.</p>
      </div>

      <div className="card">
        <div className="profile-head">
          <span className="avatar avatar--lg">{initials(user.name)}</span>
          <div>
            <h2 className="card__title">{user.name}</h2>
            <span className="profile-head__role">{user.role === 'ADMIN' ? 'Administrator' : user.businessName}</span>
          </div>
        </div>
        <dl className="detail-list">
          {rows.map(([label, value]) => (
            <div key={label} className="detail-row">
              <dt>{label}</dt>
              <dd>{value}</dd>
            </div>
          ))}
        </dl>
      </div>
    </div>
  )
}
