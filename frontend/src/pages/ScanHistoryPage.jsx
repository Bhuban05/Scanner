import { Link, useNavigate } from 'react-router-dom'
import { Radar } from 'lucide-react'
import PageHeader from '../components/ui/PageHeader'
import Card from '../components/ui/Card'
import Button from '../components/ui/Button'
import { Badge } from '../components/ui/Badge'
import { EmptyState, ErrorState, Spinner } from '../components/ui/States'
import { scansApi } from '../api/scans'
import { useAsync } from '../lib/useAsync'
import { apiErrorMessage, formatDate, titleCase } from '../lib/format'

const STATUS_TONES = { QUEUED: 'neutral', RUNNING: 'accent', COMPLETED: 'success', FAILED: 'danger', CANCELLED: 'neutral' }

export default function ScanHistoryPage() {
  const navigate = useNavigate()
  const scans = useAsync(() => scansApi.list())

  return (
    <>
      <PageHeader
        title="Scan History"
        description="Every scan you have run, newest first."
        actions={<Button icon={Radar} onClick={() => navigate('/scans/new')}>New scan</Button>}
      />
      <Card bodyClassName="p-0">
        {scans.loading ? (
          <Spinner label="Loading scans…" />
        ) : scans.error ? (
          <ErrorState message={apiErrorMessage(scans.error, 'Could not load scans.')} onRetry={scans.reload} />
        ) : scans.data.length === 0 ? (
          <EmptyState
            icon={Radar}
            title="No scans yet"
            message="Run your first scan and it will be listed here."
            action={<Button icon={Radar} onClick={() => navigate('/scans/new')}>New scan</Button>}
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="text-xs uppercase tracking-wide text-muted">
                <tr className="border-b border-line">
                  <th className="px-5 py-2.5 font-medium">#</th>
                  <th className="px-3 py-2.5 font-medium">Target</th>
                  <th className="px-3 py-2.5 font-medium">Status</th>
                  <th className="px-3 py-2.5 font-medium">Requested</th>
                  <th className="px-3 py-2.5 text-right font-medium">Ports</th>
                  <th className="px-5 py-2.5 text-right font-medium">Findings</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {scans.data.map((s) => (
                  <tr key={s.id} className="hover:bg-panel-2/50">
                    <td className="px-5 py-3 text-xs text-muted">{s.id}</td>
                    <td className="px-3 py-3">
                      <Link to={`/scans/${s.id}`} className="font-mono text-sm text-slate-100 hover:text-accent hover:underline">
                        {s.target}
                      </Link>
                      <p className="text-xs text-muted">{titleCase(s.targetType)} · {s.scanProfile}</p>
                    </td>
                    <td className="px-3 py-3">
                      <Badge tone={STATUS_TONES[s.status] || 'neutral'}>{titleCase(s.status)}</Badge>
                    </td>
                    <td className="px-3 py-3 text-xs text-muted">{formatDate(s.createdAt)}</td>
                    <td className="px-3 py-3 text-right tabular-nums text-slate-200">{s.portCount}</td>
                    <td className="px-5 py-3 text-right tabular-nums text-slate-200">{s.findingCount}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </>
  )
}
