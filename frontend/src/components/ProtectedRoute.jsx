import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { Spinner } from './ui/States'

export function ProtectedRoute() {
  const { user, initializing } = useAuth()
  const location = useLocation()
  if (initializing) return <Spinner label="Restoring session…" className="h-full" />
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  return <Outlet />
}

export function GuestRoute() {
  const { user, initializing } = useAuth()
  if (initializing) return <Spinner label="Restoring session…" className="h-full" />
  if (user) return <Navigate to="/" replace />
  return <Outlet />
}
