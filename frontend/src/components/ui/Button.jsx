import { Loader2 } from 'lucide-react'

const VARIANTS = {
  primary: 'bg-accent text-slate-950 hover:bg-accent-strong font-semibold',
  secondary: 'bg-panel-2 text-slate-100 border border-line hover:border-accent/60',
  danger: 'bg-red-500/90 text-white hover:bg-red-500 font-semibold',
  ghost: 'text-muted hover:text-slate-100 hover:bg-panel-2',
}

export default function Button({ variant = 'primary', loading = false, icon: Icon, className = '', children, disabled, ...props }) {
  return (
    <button
      className={`inline-flex items-center justify-center gap-2 rounded-lg px-4 py-2 text-sm transition-colors
        focus:outline-none focus-visible:ring-2 focus-visible:ring-accent/60 disabled:cursor-not-allowed disabled:opacity-50
        ${VARIANTS[variant]} ${className}`}
      disabled={disabled || loading}
      {...props}
    >
      {loading ? <Loader2 className="h-4 w-4 animate-spin" /> : Icon && <Icon className="h-4 w-4" />}
      {children}
    </button>
  )
}
