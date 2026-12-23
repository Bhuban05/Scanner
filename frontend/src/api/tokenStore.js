
const REFRESH_KEY = 'ans.refreshToken'

let accessToken = null

export const tokenStore = {
  getAccess: () => accessToken,
  setAccess: (t) => { accessToken = t },
  getRefresh: () => localStorage.getItem(REFRESH_KEY),
  setRefresh: (t) => (t ? localStorage.setItem(REFRESH_KEY, t) : localStorage.removeItem(REFRESH_KEY)),
  clear: () => {
    accessToken = null
    localStorage.removeItem(REFRESH_KEY)
  },
}
