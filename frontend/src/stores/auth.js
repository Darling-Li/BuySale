import { defineStore } from 'pinia'
import { http } from '../api/http'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('rice_trade_auth_token') || '',
    user: JSON.parse(localStorage.getItem('rice_trade_user') || 'null'),
    loaded: false
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.token),
    isAdmin: (state) => Boolean(state.user?.admin),
    isSuperAdmin: (state) => Boolean(state.user?.roles?.includes('SUPER_ADMIN')),
    roleLabel: (state) => state.user?.roles?.includes('SUPER_ADMIN') ? '超级管理员' : state.user?.admin ? '管理员' : '普通角色'
  },
  actions: {
    async login(username, password) {
      this.token = window.btoa(`${username}:${password}`)
      localStorage.setItem('rice_trade_auth_token', this.token)
      await this.loadMe(true)
    },
    async loadMe(loginRequest = false) {
      const response = await http.get('/auth/me', {
        headers: loginRequest ? { 'X-Login-Request': '1' } : {}
      })
      this.user = response.data
      this.loaded = true
      localStorage.setItem('rice_trade_user', JSON.stringify(this.user))
      return this.user
    },
    logout() {
      this.token = ''
      this.user = null
      this.loaded = false
      localStorage.removeItem('rice_trade_auth_token')
      localStorage.removeItem('rice_trade_user')
    }
  }
})
