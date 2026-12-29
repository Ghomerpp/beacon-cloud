import { defineStore } from 'pinia'
import http from '../api/http'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('ds_token') || '',
    user: JSON.parse(localStorage.getItem('ds_user') || 'null')
  }),
  getters: {
    role: (s) => s.user?.role || '',
    displayName: (s) => s.user?.displayName || ''
  },
  actions: {
    async login(username, password) {
      const data = await http.post('/auth/login', { username, password })
      this.token = data.token
      this.user = { username: data.username, displayName: data.displayName, role: data.role }
      localStorage.setItem('ds_token', data.token)
      localStorage.setItem('ds_user', JSON.stringify(this.user))
      return data
    },
    async logout() {
      try {
        await http.post('/auth/logout')
      } catch (e) {
        // 忽略退出接口异常
      }
      this.token = ''
      this.user = null
      localStorage.removeItem('ds_token')
      localStorage.removeItem('ds_user')
    }
  }
})
