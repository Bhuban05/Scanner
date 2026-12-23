import { useCallback, useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { History, Radar } from 'lucide-react'
import PageHeader from '../components/ui/PageHeader'
import Card from '../components/ui/Card'
import Button from '../components/ui/Button'
import { Badge } from '../components/ui/Badge'
import { ErrorState, Spinner } from '../components/ui/States'
import { scansApi } from '../api/scans'
import { apiErrorMessage, titleCase } from '../lib/format'
import { ScanResults } from './NewScanPage'

const POLL_MS = 1500
const STATUS_TONES = { QUEUED: 'neutral', RUNNING: 'accent', COMPLETED: 'success', FAILED: 'danger', CANCELLED: 'neutral' }

/** One scan from the history list: live while it runs, results when it is done. */
export default function ScanDetailPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [scan, setScan] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  const load = useCallback(async () => {
    try {
      const data = await scansApi.get(id)
      setScan(data)
      setError('')
      return data
    } catch (err) {
      setError(apiErrorMessage(err, 'Could not load this scan.'))
      return null
    } finally {
      setLoading(false)
    }
  }, [id])

  useEffect(() => {
    load()
  }, [load])

  const active = scan?.status === 'QUEUED' || scan?.status === 'RUNNING'
  useEffect(() => {
    if (!active) return undefined
    const timer = setInterval(load, POLL_MS)
    return () => clearInterval(timer)
  }, [active, load])

  const status = scan?.status

  return (
    <>
      <PageHeader
        title={`Scan #${id}`}
        description={scan ? `${scan.target} · ${titleCase(scan.targetType)} · ${scan.scanProfile}` : 'Scan details'}
        actions={
          <Button variant="secondary" icon={History} onClick={() => navigate('/scans')}>Scan history</Button>
        }
      />

      {loading && !scan ? (
        <Card><Spinner label="Loading scan…" /></Card>
      ) : error && !scan ? (
        <Card><ErrorState message={error} onRetry={load} /></Card>
      ) : !scan ? (
        <Card><ErrorState message="This scan does not exist." onRetry={() => navigate('/scans')} /></Card>
      ) : status === 'FAILED' || status === 'CANCELLED' ? (
        <Card>
          <div className="flex flex-col items-center gap-3 px-4 py-10 text-center">
            <Badge tone={STATUS_TONES[status] || 'neutral'}>{titleCase(status)}</Badge>
            <p className="text-sm text-slate-200">{scan.errorMessage || 'The scan did not complete.'}</p>
            <div className="flex gap-2">
              <Button variant="secondary" icon={History} onClick={() => navigate('/scans')}>Scan history</Button>
              <Button icon={Radar} onClick={() => navigate('/scans/new')}>New scan</Button>
            </div>
          </div>
        </Card>
      ) : active ? (
        <Card>
          <div className="flex flex-col items-center gap-3 px-4 py-10 text-center">
            <Spinner label="" />
            <p className="text-sm font-medium text-slate-200">
              Scanning <span className="font-mono text-accent">{scan.target}</span>
            </p>
            <p className="text-xs text-muted">{titleCase(status)} — this page refreshes automatically.</p>
            <Badge tone={STATUS_TONES[status] || 'neutral'}>{titleCase(status)}</Badge>
          </div>
        </Card>
      ) : (
        <ScanResults scan={scan} onAgain={() => navigate('/scans/new')} />
      )}
    </>
  )
}
