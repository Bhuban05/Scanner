import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import ChartTooltip from './ChartTooltip'

const fmtDay = (iso) => new Date(`${iso}T00:00:00Z`).toLocaleDateString(undefined, { month: 'short', day: 'numeric', timeZone: 'UTC' })

/** Scans started per day. One series, so no legend; completed/failed split is in the tooltip. */
export default function ScanActivityChart({ data, height = 220 }) {
  return (
    <ResponsiveContainer width="100%" height={height}>
      <BarChart data={data} margin={{ top: 8, right: 8, bottom: 0, left: -20 }}>
        <CartesianGrid vertical={false} stroke="#24305a" strokeDasharray="3 3" />
        <XAxis dataKey="date" tickFormatter={fmtDay} tickLine={false} axisLine={{ stroke: '#24305a' }} tick={{ fill: '#8b97b8', fontSize: 11 }} minTickGap={16} />
        <YAxis allowDecimals={false} tickLine={false} axisLine={false} tick={{ fill: '#8b97b8', fontSize: 11 }} />
        <Tooltip
          cursor={{ fill: 'rgba(148,163,184,0.08)' }}
          content={
            <ChartTooltip
              labelFormatter={(l) => fmtDay(l)}
              rows={(d) => [
                { name: 'Scans', value: d.total, color: '#22d3ee' },
                { name: 'Completed', value: d.completed },
                { name: 'Failed', value: d.failed },
              ]}
            />
          }
        />
        <Bar dataKey="total" name="Scans" fill="#22d3ee" radius={[4, 4, 0, 0]} maxBarSize={28} />
      </BarChart>
    </ResponsiveContainer>
  )
}
