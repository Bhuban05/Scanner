import axios from 'axios'
import { tokenStore } from './tokenStore'

export const api = axios.create({ baseURL: '/api', timeout: 20000 })

let onSessionExpired = () => {}
export function setSessionExpiredHandler(fn) {
  onSessionExpired = fn
}

api.interceptors.request.use((config) => {
  const token = tokenStore.getAccess()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// One refresh at a time: concurrent 401s wait for the same promise.
let refreshing = null

export async function refreshSession() {
  const refreshToken = tokenStore.getRefresh()
  if (!refreshToken) throw new Error('No refresh token')
  if (!refreshing) {
    refreshing = axios
      .post('/api/auth/refresh', { refreshToken })
      .then(({ data }) => {
        tokenStore.setAccess(data.accessToken)
        tokenStore.setRefresh(data.refreshToken)
        return data
      })
      .finally(() => { refreshing = null })
  }
  return refreshing
}

api.interceptors.response.use(
  (res) => res,
  async (error) => {
    const original = error.config
    const isAuthCall = original?.url?.startsWith('/auth/')
    if (error.response?.status === 401 && !original._retried && !isAuthCall && tokenStore.getRefresh()) {
      original._retried = true
      try {
        await refreshSession()
        return api(original)
      } catch {
        tokenStore.clear()
        onSessionExpired()
      }
    }
    return Promise.reject(error)
  },
)
