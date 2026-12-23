import { Bar, BarChart, Cell, LabelList, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { SEVERITY_COLORS, titleCase } from '../../lib/format'
import ChartTooltip from './ChartTooltip'

/**
 * Horizontal bars for a count per category (severity, risk category).
 * The category name is on the axis and the count at the bar end, so colour is never the only cue.
 */
export default function CategoryBarChart({ data, height = 220 }) {
  const rows = data.map((d) => ({ ...d, name: titleCase(d.label), fill: SEVERITY_COLORS[d.label] || SEVERITY_COLORS.INFO }))
  return (
    <ResponsiveContainer width="100%" height={height}>
      <BarChart data={rows} layout="vertical" margin={{ top: 0, right: 36, bottom: 0, left: 0 }} barCategoryGap={6}>
        <XAxis type="number" hide allowDecimals={false} />
        <YAxis
          type="category"
          dataKey="name"
          width={96}
          tickLine={false}
          axisLine={false}
          tick={{ fill: '#cbd5e1', fontSize: 12 }}
        />
        <Tooltip
          cursor={{ fill: 'rgba(148,163,184,0.08)' }}
          content={<ChartTooltip labelFormatter={(l) => l} rows={(d) => [{ name: 'Findings', value: d.count, color: d.fill }]} />}
        />
        <Bar dataKey="count" radius={[0, 4, 4, 0]} maxBarSize={22} minPointSize={2}>
          {rows.map((r) => <Cell key={r.label} fill={r.fill} />)}
          <LabelList dataKey="count" position="right" fill="#e2e8f0" fontSize={12} />
        </Bar>
      </BarChart>
    </ResponsiveContainer>
  )
}
