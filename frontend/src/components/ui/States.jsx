import { AlertTriangle, Inbox, Loader2, RotateCw } from 'lucide-react'
import Button from './Button'

export function Spinner({ label = 'Loading…', className = '' }) {
  return (
    <div className={`flex items-center justify-center gap-2 py-10 text-sm text-muted ${className}`} role="status">
      <Loader2 className="h-4 w-4 animate-spin text-accent" />
      {label}
    </div>
  )
}

export function Skeleton({ className = '' }) {
  return <div className={`animate-pulse rounded-md bg-panel-2 ${className}`} />
}

export function EmptyState({ icon: Icon = Inbox, title, message, action }) {
  return (
    <div className="flex flex-col items-center justify-center px-4 py-10 text-center">
      <div className="mb-3 rounded-full bg-panel-2 p-3">
        <Icon className="h-5 w-5 text-muted" />
      </div>
      <p className="text-sm font-medium text-slate-200">{title}</p>
      {message && <p className="mt-1 max-w-sm text-xs text-muted">{message}</p>}
      {action && <div className="mt-4">{action}</div>}
    </div>
  )
}

export function ErrorState({ message = 'Could not load data.', onRetry }) {
  return (
    <div className="flex flex-col items-center justify-center px-4 py-10 text-center" role="alert">
      <div className="mb-3 rounded-full bg-red-500/10 p-3">
        <AlertTriangle className="h-5 w-5 text-red-400" />
      </div>
      <p className="text-sm text-slate-200">{message}</p>
      {onRetry && (
        <Button variant="secondary" icon={RotateCw} className="mt-4" onClick={onRetry}>
          Retry
        </Button>
      )}
    </div>
  )
}
