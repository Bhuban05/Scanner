import { NavLink } from 'react-router-dom'
import { ShieldCheck, X } from 'lucide-react'
import { NAV_ITEMS } from '../../lib/navigation'

export default function Sidebar({ open, onClose }) {
  return (
    <>
      {open && <div className="fixed inset-0 z-20 bg-black/50 lg:hidden" onClick={onClose} />}
      <aside
        className={`fixed inset-y-0 left-0 z-30 flex w-64 flex-col border-r border-line bg-panel transition-transform lg:translate-x-0
          ${open ? 'translate-x-0' : '-translate-x-full'}`}
      >
        <div className="flex h-16 items-center gap-3 border-b border-line px-5">
          <ShieldCheck className="h-6 w-6 text-accent" />
          <div className="leading-tight">
            <p className="text-sm font-semibold text-slate-50">AlgoScan</p>
            <p className="text-[11px] text-muted">Network & Vulnerability Scanner</p>
          </div>
          <button className="ml-auto text-muted lg:hidden" onClick={onClose} aria-label="Close menu">
            <X className="h-5 w-5" />
          </button>
        </div>
        <nav className="flex-1 overflow-y-auto px-3 py-4">
          <ul className="space-y-0.5">
            {NAV_ITEMS.map(({ to, label, icon: Icon, end, phase }) => (
              <li key={to}>
                <NavLink
                  to={to}
                  end={end}
                  onClick={onClose}
                  className={({ isActive }) =>
                    `group flex items-center gap-3 rounded-lg px-3 py-2 text-sm transition-colors
                    ${isActive ? 'bg-accent/10 text-accent' : 'text-slate-300 hover:bg-panel-2 hover:text-slate-50'}`
                  }
                >
                  <Icon className="h-4 w-4 shrink-0" />
                  <span className="flex-1">{label}</span>
                  {phase && <span className="rounded bg-panel-2 px-1.5 py-0.5 text-[10px] text-muted">P{phase}</span>}
                </NavLink>
              </li>
            ))}
          </ul>
        </nav>
        <p className="border-t border-line px-5 py-3 text-[11px] leading-relaxed text-muted">
          Scan only systems you own or are explicitly authorised to test.
        </p>
      </aside>
    </>
  )
}
