import { titleCase } from '../../lib/format'

/** Shared tooltip: text in text inks, colour only on the swatch. */
export default function ChartTooltip({ active, payload, label, labelFormatter, rows }) {
  if (!active || !payload?.length) return null
  const datum = payload[0].payload
  const lines = rows ? rows(datum) : payload.map((p) => ({ name: p.name, value: p.value, color: p.payload.fill || p.color }))
  return (
    <div className="rounded-lg border border-line bg-panel-2 px-3 py-2 text-xs shadow-xl shadow-black/40">
      <p className="mb-1 font-medium text-slate-100">{labelFormatter ? labelFormatter(label, datum) : titleCase(label)}</p>
      {lines.map((l) => (
        <div key={l.name} className="flex items-center gap-2 text-slate-300">
          {l.color && <span className="h-2 w-2 rounded-sm" style={{ backgroundColor: l.color }} />}
          <span className="flex-1">{l.name}</span>
          <span className="tabular-nums text-slate-100">{l.value}</span>
        </div>
      ))}
    </div>
  )
}
