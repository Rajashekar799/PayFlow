import { NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { initials } from '../utils/format'
import type { ReactNode } from 'react'

const NAV_ITEMS = [
  { to: '/dashboard', label: 'Dashboard', icon: '▦' },
  { to: '/payments', label: 'Payments', icon: '◈' },
  { to: '/payments/create', label: 'Create Payment', icon: '＋' },
  { to: '/profile', label: 'Profile', icon: '●' },
]

export function Layout({ children }: { children: ReactNode }) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="sidebar__brand">
          <span className="sidebar__logo">P</span>
          <span className="sidebar__brand-name">PayFlow</span>
        </div>
        <nav className="sidebar__nav">
          {user?.role === 'ADMIN' && (
            <NavLink to="/admin" className={({ isActive }) => `nav-item${isActive ? ' nav-item--active' : ''}`}>
              <span className="nav-item__icon">⚙</span>
              <span>Admin</span>
            </NavLink>
          )}
          {NAV_ITEMS.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === '/payments' || item.to === '/payments/create'}
              className={({ isActive }) => `nav-item${isActive ? ' nav-item--active' : ''}`}
            >
              <span className="nav-item__icon">{item.icon}</span>
              <span>{item.label}</span>
            </NavLink>
          ))}
        </nav>
        <div className="sidebar__footer">
          <div className="sidebar__user">
            <span className="avatar">{initials(user?.name)}</span>
            <div className="sidebar__user-meta">
              <span className="sidebar__user-name">{user?.name}</span>
              <span className="sidebar__user-role">{user?.role === 'ADMIN' ? 'Administrator' : user?.businessName}</span>
            </div>
          </div>
          <button className="btn btn--ghost btn--sm sidebar__logout" onClick={handleLogout}>
            Sign out
          </button>
        </div>
      </aside>
      <main className="main">
        <header className="topbar">
          <div className="topbar__spacer" />
          <NavLink to="/payments/create" className="btn btn--primary btn--sm">
            ＋ New Payment
          </NavLink>
        </header>
        <div className="main__content">{children}</div>
      </main>
    </div>
  )
}
