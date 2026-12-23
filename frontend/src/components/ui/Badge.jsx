import { SEVERITY_COLORS, titleCase } from '../../lib/format'

/** Severity or risk-category pill. Colour always comes from the shared severity scale. */
export function SeverityBadge({ value }) {
  if (!value) return <span className="text-xs text-muted">Not scored</span>
  const color = SEVERITY_COLORS[value] || SEVERITY_COLORS.INFO
  return (
    <span
      className="inline-flex items-center gap-1.5 rounded-md px-2 py-0.5 text-xs font-medium"
      style={{ color, backgroundColor: `${color}1f`, boxShadow: `inset 0 0 0 1px ${color}55` }}
    >
      <span className="h-1.5 w-1.5 rounded-full" style={{ backgroundColor: color }} />
      {titleCase(value)}
    </span>
  )
}

export function Badge({ children, tone = 'neutral' }) {
  const tones = {
    neutral: 'bg-panel-2 text-slate-300 ring-line',
    accent: 'bg-accent/10 text-accent ring-accent/30',
    success: 'bg-emerald-500/10 text-emerald-400 ring-emerald-500/30',
    danger: 'bg-red-500/10 text-red-400 ring-red-500/30',
  }
  return <span className={`inline-flex rounded-md px-2 py-0.5 text-xs font-medium ring-1 ring-inset ${tones[tone]}`}>{children}</span>
}
