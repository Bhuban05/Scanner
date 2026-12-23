export default function StatCard({ label, value, icon: Icon, color, loading }) {
  return (
    <div className="rounded-xl border border-line bg-panel p-4">
      <div className="flex items-center justify-between">
        <p className="text-xs font-medium uppercase tracking-wide text-muted">{label}</p>
        {Icon && <Icon className="h-4 w-4" style={{ color: color || 'var(--color-muted)' }} />}
      </div>
      {loading ? (
        <div className="mt-3 h-7 w-16 animate-pulse rounded bg-panel-2" />
      ) : (
        <p className="mt-2 text-2xl font-semibold tabular-nums" style={color ? { color } : undefined}>
          {value?.toLocaleString?.() ?? value}
        </p>
      )}
    </div>
  )
}
