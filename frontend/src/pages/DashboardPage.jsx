import {
  Activity, AlertOctagon, AlertTriangle, Bug, CheckCircle2, CircleDot, Gauge, Loader, Radar, Server, ShieldAlert, Signal,
} from 'lucide-react'
import PageHeader from '../components/ui/PageHeader'
import Card from '../components/ui/Card'
import StatCard from '../components/ui/StatCard'
import { SeverityBadge } from '../components/ui/Badge'
import { EmptyState, ErrorState, Spinner } from '../components/ui/States'
import CategoryBarChart from '../components/charts/CategoryBarChart'
import ScanActivityChart from '../components/charts/ScanActivityChart'
import { dashboardApi } from '../api/dashboard'
import { useAsync } from '../lib/useAsync'
import { SEVERITY_COLORS, apiErrorMessage, formatDate, formatScore, titleCase } from '../lib/format'

function Section({ query, empty, children }) {
  if (query.loading) return <Spinner />
  if (query.error) return <ErrorState message={apiErrorMessage(query.error, 'Could not load this panel.')} onRetry={query.reload} />
  if (empty(query.data)) return children.empty
  return children.content(query.data)
}

const noFindings = (
  <EmptyState
    icon={Bug}
    title="No findings yet"
    message="Findings appear here after authorised scans complete. Target management and scanning arrive in Phases 2–4."
  />
)

export default function DashboardPage() {
  const overview = useAsync(dashboardApi.overview)
  const severity = useAsync(dashboardApi.severity)
  const risk = useAsync(dashboardApi.riskDistribution)
  const activity = useAsync(() => dashboardApi.scanActivity(14))
  const topAssets = useAsync(() => dashboardApi.topAssets(5))
  const recent = useAsync(() => dashboardApi.recentFindings(8))
  const highest = useAsync(() => dashboardApi.highestRisk(8))

  const o = overview.data
  const allZero = (rows) => !rows || rows.every((r) => r.count === 0)

  return (
    <>
      <PageHeader title="Security Dashboard" description="Live figures computed from the scan database." />

      {overview.error ? (
        <Card className="mb-6"><ErrorState message={apiErrorMessage(overview.error)} onRetry={overview.reload} /></Card>
      ) : (
        <>
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-5">
            <StatCard label="Total scans" value={o?.totalScans} icon={Radar} loading={overview.loading} />
            <StatCard label="Completed" value={o?.completedScans} icon={CheckCircle2} loading={overview.loading} />
            <StatCard label="Running" value={o?.runningScans} icon={Loader} loading={overview.loading} />
            <StatCard label="Assets" value={o?.totalAssets} icon={Server} loading={overview.loading} />
            <StatCard label="Open ports" value={o?.totalOpenPorts} icon={Signal} loading={overview.loading} />
          </div>
          <div className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-5">
            <StatCard label="Vulnerabilities" value={o?.totalVulnerabilities} icon={Bug} loading={overview.loading} />
            <StatCard label="Critical" value={o?.critical} icon={AlertOctagon} color={SEVERITY_COLORS.CRITICAL} loading={overview.loading} />
            <StatCard label="High" value={o?.high} icon={ShieldAlert} color={SEVERITY_COLORS.HIGH} loading={overview.loading} />
            <StatCard label="Medium" value={o?.medium} icon={AlertTriangle} color={SEVERITY_COLORS.MEDIUM} loading={overview.loading} />
            <StatCard label="Low" value={o?.low} icon={CircleDot} color={SEVERITY_COLORS.LOW} loading={overview.loading} />
          </div>
        </>
      )}

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <Card title="Vulnerability severity" subtitle="Scanner-reported severity, false positives excluded">
          <Section query={severity} empty={allZero}>
            {{ empty: noFindings, content: (d) => <CategoryBarChart data={d} /> }}
          </Section>
        </Card>
        <Card title="Calculated risk distribution" subtitle="Weighted risk score categories (scoring in Phase 7)">
          <Section query={risk} empty={allZero}>
            {{ empty: noFindings, content: (d) => <CategoryBarChart data={d} height={250} /> }}
          </Section>
        </Card>
      </div>

      <Card className="mt-6" title="Scan activity" subtitle="Scans created per day, last 14 days (UTC)">
        <Section query={activity} empty={(d) => !d || d.every((p) => p.total === 0)}>
          {{
            empty: <EmptyState icon={Activity} title="No scans in the last 14 days" message="Scan activity will be charted once scans are run." />,
            content: (d) => <ScanActivityChart data={d} />,
          }}
        </Section>
      </Card>

      <div className="mt-6 grid gap-6 lg:grid-cols-5">
        <Card className="lg:col-span-2" title="Top vulnerable assets" subtitle="By open finding count" bodyClassName="p-0">
          <Section query={topAssets} empty={(d) => !d?.length}>
            {{
              empty: <EmptyState icon={Server} title="No vulnerable assets" message="Assets with open findings will be ranked here." />,
              content: (d) => (
                <ul className="divide-y divide-line">
                  {d.map((a) => (
                    <li key={a.ipAddress} className="flex items-center gap-3 px-5 py-3">
                      <div className="min-w-0 flex-1">
                        <p className="truncate font-mono text-sm text-slate-100">{a.ipAddress}</p>
                        <p className="truncate text-xs text-muted">{a.hostname || 'No hostname'}</p>
                      </div>
                      <div className="text-right text-xs">
                        <p className="text-slate-200"><span className="tabular-nums">{a.findings}</span> findings</p>
                        <p className="text-muted">{a.critical} critical · {a.high} high</p>
                      </div>
                    </li>
                  ))}
                </ul>
              ),
            }}
          </Section>
        </Card>

        <Card className="lg:col-span-3" title="Highest calculated risk" subtitle="Open findings ordered by stored risk score" bodyClassName="p-0"
          action={<Gauge className="h-4 w-4 text-muted" />}>
          <Section query={highest} empty={(d) => !d?.length}>
            {{
              empty: <EmptyState icon={Gauge} title="No scored findings" message="Risk scores are calculated by the Weighted Risk Scoring algorithm (Phase 7)." />,
              content: (d) => <FindingTable rows={d} showRisk />,
            }}
          </Section>
        </Card>
      </div>

      <Card className="mt-6" title="Recently discovered findings" bodyClassName="p-0">
        <Section query={recent} empty={(d) => !d?.length}>
          {{ empty: noFindings, content: (d) => <FindingTable rows={d} /> }}
        </Section>
      </Card>
    </>
  )
}

function FindingTable({ rows, showRisk = false }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full text-left text-sm">
        <thead className="text-xs uppercase tracking-wide text-muted">
          <tr className="border-b border-line">
            <th className="px-5 py-2.5 font-medium">Finding</th>
            <th className="px-3 py-2.5 font-medium">Asset</th>
            <th className="px-3 py-2.5 font-medium">Severity</th>
            {showRisk ? <th className="px-5 py-2.5 text-right font-medium">Risk</th> : <th className="px-5 py-2.5 font-medium">Found</th>}
          </tr>
        </thead>
        <tbody className="divide-y divide-line">
          {rows.map((f) => (
            <tr key={f.id} className="hover:bg-panel-2/50">
              <td className="max-w-xs px-5 py-2.5">
                <p className="truncate text-slate-100">{f.title}</p>
                <p className="text-xs text-muted">{titleCase(f.source)}{f.cveId && ` · ${f.cveId}`}</p>
              </td>
              <td className="px-3 py-2.5 font-mono text-xs text-slate-300">{f.assetIp || '—'}</td>
              <td className="px-3 py-2.5"><SeverityBadge value={f.severity} /></td>
              {showRisk ? (
                <td className="px-5 py-2.5 text-right">
                  <span className="tabular-nums text-slate-100">{formatScore(f.riskScore)}</span>
                  <div className="mt-0.5"><SeverityBadge value={f.riskCategory} /></div>
                </td>
              ) : (
                <td className="whitespace-nowrap px-5 py-2.5 text-xs text-muted">{formatDate(f.createdAt)}</td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
