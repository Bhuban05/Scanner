export const SEVERITIES = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO']

export const SEVERITY_COLORS = {
  // Checked with a colour-vision-deficiency validator against the dark panel surface.
  CRITICAL: '#e5484d',
  HIGH: '#fb923c',
  MEDIUM: '#fde047',
  LOW: '#38bdf8',
  INFO: '#6b7a99',
  INFORMATIONAL: '#6b7a99',
  NOT_SCORED: '#475569',
}

export function titleCase(s) {
  if (!s) return ''
  return s.toLowerCase().replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase())
}

export function formatDate(iso, withTime = true) {
  if (!iso) return '—'
  const d = new Date(iso)
  return withTime
    ? d.toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' })
    : d.toLocaleDateString(undefined, { dateStyle: 'medium' })
}

/** Renders a number that may be absent; never invents a value. */
export function formatScore(value, digits = 1) {
  if (value === null || value === undefined) return 'Not scored'
  return Number(value).toFixed(digits)
}

export function apiErrorMessage(err, fallback = 'Something went wrong') {
  const data = err?.response?.data
  if (data?.fieldErrors) {
    const [field, msg] = Object.entries(data.fieldErrors)[0]
    return `${titleCase(field)} ${msg}`
  }
  if (data?.message) return data.message
  if (err?.code === 'ERR_NETWORK') return 'Cannot reach the server. Is the backend running?'
  return fallback
}
