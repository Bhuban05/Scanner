import { api } from './client'

export const scansApi = {
  /** Queues a scan; poll `get(id)` until status is COMPLETED or FAILED. */
  create: (target) => api.post('/scans', { target }).then((r) => r.data),
  /** One scan with its assets, ports and findings. */
  get: (id) => api.get(`/scans/${id}`).then((r) => r.data),
  /** Recent scans with counts only, newest first. */
  list: (limit = 20) => api.get('/scans', { params: { limit } }).then((r) => r.data),
}
