import { createContext, useCallback, useContext, useMemo, useState } from 'react'
import { AlertTriangle, CheckCircle2, Info, X } from 'lucide-react'

const ToastContext = createContext(null)

const STYLES = {
  success: { icon: CheckCircle2, cls: 'text-emerald-400' },
  error: { icon: AlertTriangle, cls: 'text-red-400' },
  info: { icon: Info, cls: 'text-accent' },
}

let nextId = 1

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])

  const dismiss = useCallback((id) => setToasts((t) => t.filter((x) => x.id !== id)), [])

  const push = useCallback(
    (type, message) => {
      const id = nextId++
      setToasts((t) => [...t.slice(-3), { id, type, message }])
      setTimeout(() => dismiss(id), 4500)
    },
    [dismiss],
  )

  const toast = useMemo(
    () => ({
      success: (m) => push('success', m),
      error: (m) => push('error', m),
      info: (m) => push('info', m),
    }),
    [push],
  )

  return (
    <ToastContext.Provider value={toast}>
      {children}
      <div className="pointer-events-none fixed bottom-4 right-4 z-50 flex w-80 flex-col gap-2" aria-live="polite">
        {toasts.map(({ id, type, message }) => {
          const { icon: Icon, cls } = STYLES[type]
          return (
            <div key={id} className="pointer-events-auto flex items-start gap-3 rounded-lg border border-line bg-panel-2 p-3 shadow-xl shadow-black/40">
              <Icon className={`mt-0.5 h-4 w-4 shrink-0 ${cls}`} />
              <p className="flex-1 text-sm text-slate-200">{message}</p>
              <button onClick={() => dismiss(id)} className="text-muted hover:text-slate-100" aria-label="Dismiss">
                <X className="h-4 w-4" />
              </button>
            </div>
          )
        })}
      </div>
    </ToastContext.Provider>
  )
}

export function useToast() {
  const ctx = useContext(ToastContext)
  if (!ctx) throw new Error('useToast must be used inside ToastProvider')
  return ctx
}
