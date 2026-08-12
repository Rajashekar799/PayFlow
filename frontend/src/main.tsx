import React from 'react'
import ReactDOM from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext'
import { ToastProvider } from './components/Toast'
import { setUnauthorizedHandler } from './api/client'
import { useAuth } from './auth/AuthContext'
import App from './App'
import './index.css'

function AuthWiring() {
  const { logout } = useAuth()
  setUnauthorizedHandler(() => {
    logout()
    window.location.assign('/login')
  })
  return null
}

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <ToastProvider>
          <AuthWiring />
          <App />
        </ToastProvider>
      </AuthProvider>
    </BrowserRouter>
  </React.StrictMode>,
)
