import { defineStore } from 'pinia'
import { get, post } from '@/api/request'
import { getToken, clearToken } from '@/utils/auth'
export const useUserStore = defineStore('user', {
  state: () => ({ member: null, cardRemain: 0, couponCount: 0, unread: 0, imUnread: 0, friendApplies: 0, inviteCount: 0, ownerBases: [], agent: null, inviteBannerBeans: 100, refereeCount: 0, orgCount: 0, isMerchant: false }),
  getters: { logged: () => !!getToken() },
  actions: {
    async load() {
      if (!getToken()) return
      const r = await get('/app/mine/info', null, { silent: true })
      Object.assign(this, r.data)
    },
    async logout() { try { await post('/app/auth/logout') } catch { /* ignore */ } clearToken(); this.$reset() }
  }
})
