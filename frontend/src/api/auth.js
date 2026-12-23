import { api } from './client'

export const authApi = {
  login: (body) => api.post('/auth/login', body).then((r) => r.data),
  register: (body) => api.post('/auth/register', body).then((r) => r.data),
  logout: (refreshToken) => api.post('/auth/logout', { refreshToken }),
}

export const userApi = {
  me: () => api.get('/users/me').then((r) => r.data),
  updateMe: (body) => api.put('/users/me', body).then((r) => r.data),
  changePassword: (body) => api.post('/users/me/password', body),
  list: (page = 0, size = 50) => api.get('/users', { params: { page, size } }).then((r) => r.data),
  update: (id, body) => api.patch(`/users/${id}`, body).then((r) => r.data),
}
