import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { Play, Radar, History, Server } from 'lucide-react'
import PageHeader from '../components/ui/PageHeader'
import Card from '../components/ui/Card'
import Input from '../components/ui/Input'
import Button from '../components/ui/Button'
import { Badge, SeverityBadge } from '../components/ui/Badge'
import { EmptyState, ErrorState, Spinner } from '../components/ui/States'
import { scansApi } from '../api/scans'
import { apiErrorMessage, formatScore, titleCase } from '../lib/format'

const POLL_MS = 1500
const MAX_POLLS = 120 // ~3 minutes, past nmap's own 120 s cap
const STATUS_TONES = { QUEUED: 'neutral', RUNNING: 'accent', COMPLETED: 'success', FAILED: 'danger', CANCELLED: 'neutral' }

export default function NewScanPage() {
  const [target, setTarget] = useState('')
  const [formError, setFormError] = useState('')
  const [serverError, setServerError] = useState('')
  const [starting, setStarting] = useState(false)
  const [scan, setScan] = useState(null)
  const [elapsed, setElapsed] = useState(0)
  const pollFailures = useRef(0)

  const status = scan?.status ?? null
  const active = status === 'QUEUED' || status === 'RUNNING'

  // Poll the scan while it is queued or running. Keyed on the scan id, so the
  // interval survives each refresh of the response object.
  useEffect(() => {
    if (!active || !scan) return undefined
    let cancelled = false
    let polls = 0
    const tick = async () => {
      if (cancelled) return
      polls += 1
      try {
        const data = await scansApi.get(scan.id)
        if (cancelled) return
        pollFailures.current = 0
        setScan(data)
      } catch (err) {
        if (cancelled) return
        pollFailures.current += 1
        if (pollFailures.current >= 3) {
          setScan((s) => s && { ...s, status: 'FAILED', errorMessage: apiErrorMessage(err, 'Lost contact with the server while polling the scan.') })
        }
      }
      if (polls >= MAX_POLLS) {
        setScan((s) => s && { ...s, status: 'FAILED', errorMessage: 'The scan is taking longer than expected. Check the backend logs.' })
      }
    }
    const timer = setInterval(tick, POLL_MS)
    return () => { cancelled = true; clearInterval(timer) }
  }, [active, scan])

  // Seconds counter while a scan runs.
  useEffect(() => {
    if (!active) return undefined
    setElapsed(0)
    const timer = setInterval(() => setElapsed((s) => s + 1), 1000)
    return () => clearInterval(timer)
  }, [active])

  const onSubmit = async (event) => {
    event.preventDefault()
    setServerError('')
    const value = target.trim()
    if (!value) {
      setFormError('Enter a URL, hostname or IP address.')
      return
    }
    if (value.length > 500) {
      setFormError('That target is too long.')
      return
    }
    setFormError('')
    setStarting(true)
    try {
      pollFailures.current = 0
      setScan(await scansApi.create(value))
    } catch (err) {
      setServerError(apiErrorMessage(err, 'Could not start the scan.'))
    } finally {
      setStarting(false)
    }
  }

  const reset = () => {
    setScan(null)
    setServerError('')
    setFormError('')
  }

  return (
    <>
      <PageHeader
        title="New Scan"
        description="Run an nmap scan against a host you are authorised to test. Only scan systems you own or have permission to test."
        actions={
          <Link to="/scans">
            <Button variant="secondary" icon={History}>Scan history</Button>
          </Link>
        }
      />

      <Card className="mb-6">
        <form onSubmit={onSubmit} className="flex flex-wrap items-end gap-3" noValidate>
          <Input
            className="min-w-64 flex-1"
            label="Target"
            placeholder="https://example.com or 192.168.1.1"
            hint="URL, hostname or IPv4 address — the 100 most common TCP ports are scanned."
            error={formError}
            value={target}
            onChange={(e) => setTarget(e.target.value)}
            disabled={active}
          />
          <Button type="submit" icon={Play} loading={starting} disabled={active}>
            {active ? 'Scanning…' : 'Start scan'}
          </Button>
        </form>
        {serverError && (
          <p className="mt-3 rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-sm text-red-300" role="alert">
            {serverError}
          </p>
        )}
      </Card>

      {!scan && (
        <Card>
          <EmptyState
            icon={Radar}
            title="No scan yet"
            message="Enter a target above and press Start scan. Results appear here while the dashboard updates in real time."
          />
        </Card>
      )}

      {scan && active && (
        <Card>
          <div className="flex flex-col items-center justify-center gap-3 px-4 py-10 text-center">
            <Spinner label="" />
            <p className="text-sm font-medium text-slate-200">
              Scanning <span className="font-mono text-accent">{scan.target}</span>
            </p>
            <p className="text-xs text-muted">
              {titleCase(scan.status)} · {scan.scanProfile} · {elapsed}s elapsed
            </p>
            <Badge tone={STATUS_TONES[scan.status] || 'neutral'}>{titleCase(scan.status)}</Badge>
            <p className="max-w-md text-xs text-muted">
              nmap is probing the 100 most common TCP ports with version detection. This usually takes a few seconds.
            </p>
          </div>
        </Card>
      )}

      {scan && status === 'FAILED' && (
        <Card>
          <ErrorState message={scan.errorMessage || 'The scan failed.'} onRetry={reset} />
        </Card>
      )}

      {scan && status === 'COMPLETED' && <ScanResults scan={scan} onAgain={reset} />}
    </>
  )
}

export function ScanResults({ scan, onAgain }) {
  const duration = scan.startedAt && scan.completedAt
    ? Math.max(1, Math.round((new Date(scan.completedAt) - new Date(scan.startedAt)) / 1000))
    : null

  return (
    <>
      <div className="mb-6 grid grid-cols-2 gap-3 sm:grid-cols-4">
        <SummaryTile label="Status" value={<Badge tone="success">Completed</Badge>} />
        <SummaryTile label="Open ports" value={scan.portCount} />
        <SummaryTile label="Findings" value={scan.findingCount} />
        <SummaryTile label="Duration" value={duration ? `${duration}s` : '—'} />
      </div>

      <Card title={`Open ports on ${scan.target}`} subtitle="Ports reported open by nmap" bodyClassName="p-0" className="mb-6">
        {scan.ports.length === 0 ? (
          <EmptyState
            icon={Server}
            title="No open ports found"
            message="The host answered, but every one of the 100 probed TCP ports was closed or filtered."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="text-xs uppercase tracking-wide text-muted">
                <tr className="border-b border-line">
                  <th className="px-5 py-2.5 font-medium">Port</th>
                  <th className="px-3 py-2.5 font-medium">Protocol</th>
                  <th className="px-3 py-2.5 font-medium">State</th>
                  <th className="px-3 py-2.5 font-medium">Service</th>
                  <th className="px-5 py-2.5 font-medium">Product</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {scan.ports.map((p) => (
                  <tr key={`${p.protocol}-${p.portNumber}`} className="hover:bg-panel-2/50">
                    <td className="px-5 py-2.5 font-mono text-slate-100">{p.portNumber}</td>
                    <td className="px-3 py-2.5 text-slate-300">{p.protocol}</td>
                    <td className="px-3 py-2.5"><Badge tone="success">{titleCase(p.state)}</Badge></td>
                    <td className="px-3 py-2.5 font-mono text-xs text-slate-300">{p.serviceName || '—'}</td>
                    <td className="px-5 py-2.5 text-xs text-muted">
                      {[p.product, p.version].filter(Boolean).join(' ') || '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      <Card title="Findings" subtitle="One finding per open port, scored by the Weighted Risk Scoring algorithm" bodyClassName="p-0">
        {scan.findings.length === 0 ? (
          <EmptyState title="No findings" message="Nothing was reported for this scan." />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="text-xs uppercase tracking-wide text-muted">
                <tr className="border-b border-line">
                  <th className="px-5 py-2.5 font-medium">Finding</th>
                  <th className="px-3 py-2.5 font-medium">Severity</th>
                  <th className="px-3 py-2.5 font-medium">Asset</th>
                  <th className="px-5 py-2.5 text-right font-medium">Risk</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {scan.findings.map((f) => (
                  <tr key={f.id} className="hover:bg-panel-2/50">
                    <td className="max-w-md px-5 py-2.5">
                      <p className="truncate text-slate-100">{f.title}</p>
                      <p className="truncate text-xs text-muted">{titleCase(f.source)}{f.cveId && ` · ${f.cveId}`}</p>
                    </td>
                    <td className="px-3 py-2.5"><SeverityBadge value={f.severity} /></td>
                    <td className="px-3 py-2.5 font-mono text-xs text-slate-300">{f.assetIp || '—'}</td>
                    <td className="px-5 py-2.5 text-right">
                      <span className="tabular-nums text-slate-100">{formatScore(f.riskScore)}</span>
                      {f.riskCategory && (
                        <div className="mt-0.5"><SeverityBadge value={f.riskCategory} /></div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        <div className="flex items-center justify-between border-t border-line px-5 py-3">
          <p className="text-xs text-muted">Results are saved to the database and feed the dashboard.</p>
          <div className="flex gap-2">
            <Link to="/"><Button variant="secondary" icon={Radar}>View dashboard</Button></Link>
            <Button onClick={onAgain}>Scan another target</Button>
          </div>
        </div>
      </Card>
    </>
  )
}

function SummaryTile({ label, value }) {
  return (
    <div className="rounded-xl border border-line bg-panel px-4 py-3">
      <p className="text-xs text-muted">{label}</p>
      <div className="mt-1 text-lg font-semibold tabular-nums text-slate-50">{value}</div>
    </div>
  )
}
