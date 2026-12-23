import { ShieldCheck } from 'lucide-react'

export default function AuthLayout({ title, subtitle, children, footer }) {
  return (
    <div className="flex min-h-full items-center justify-center px-4 py-12">
      <div className="w-full max-w-md">
        <div className="mb-8 flex flex-col items-center text-center">
          <div className="mb-4 rounded-2xl border border-accent/30 bg-accent/10 p-3">
            <ShieldCheck className="h-8 w-8 text-accent" />
          </div>
          <h1 className="text-xl font-semibold text-slate-50">{title}</h1>
          <p className="mt-1 text-sm text-muted">{subtitle}</p>
        </div>
        <div className="rounded-xl border border-line bg-panel p-6 shadow-2xl shadow-black/30">{children}</div>
        {footer && <p className="mt-6 text-center text-sm text-muted">{footer}</p>}
      </div>
    </div>
  )
}
