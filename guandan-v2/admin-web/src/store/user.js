import { defineStore } from 'pinia'
import { get, post } from '@/api/request'
import { clearToken } from '@/utils/auth'

export const useUserStore = defineStore('user', {
  state: () => ({ user: null, roles: [], perms: [], menus: [], loaded: false }),
  actions: {
    async load() {
      const [info, menus] = await Promise.all([get('/auth/info'), get('/auth/menus')])
      this.user = info.data.user
      this.roles = info.data.roles
      this.perms = info.data.perms
      this.menus = menus.data
      this.loaded = true
    },
    async logout() {
      try { await post('/auth/logout') } catch { /* ignore */ }
      clearToken()
      this.$reset()
    }
  }
})
