import { api } from './client'

const get = (path, params) => api.get(`/dashboard/${path}`, { params }).then((r) => r.data)

export const dashboardApi = {
  overview: () => get('overview'),
  severity: () => get('severity'),
  riskDistribution: () => get('risk-distribution'),
  scanActivity: (days = 14) => get('scan-activity', { days }),
  topAssets: (limit = 5) => get('top-assets', { limit }),
  recentFindings: (limit = 8) => get('recent-findings', { limit }),
  highestRisk: (limit = 8) => get('highest-risk', { limit }),
}
