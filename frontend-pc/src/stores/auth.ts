import { defineStore } from 'pinia'
import { ref } from 'vue'
import request, { clearStoredToken, getStoredToken, setStoredToken } from '@/utils/request'

export interface MenuItem {
  id: number
  parentId: number
  menuName: string
  menuType: string
  path?: string
  component?: string
  permCode?: string
  icon?: string
  children?: MenuItem[]
}

export const useAuthStore = defineStore('auth', () => {
  const user = ref<any>(null)
  const menus = ref<MenuItem[]>([])
  const permissions = ref<string[]>([])
  const roles = ref<string[]>([])
  const loaded = ref(false)

  async function login(payload: {
    username: string
    password: string
    captchaUuid: string
    captchaCode: string
    rememberLogin: boolean
  }) {
    const res: any = await request.post('/auth/login', payload)
    const d = res.data
    setStoredToken(d.token, payload.rememberLogin, d.expireSeconds || 30 * 24 * 3600)
    user.value = d.user
    menus.value = d.menus || []
    permissions.value = d.permissions || []
    roles.value = d.roles || []
    loaded.value = true
    return d
  }

  async function fetchProfile() {
    if (!getStoredToken()) return false
    try {
      const res: any = await request.get('/auth/me')
      const d = res.data
      user.value = d.user
      menus.value = d.menus || []
      permissions.value = d.permissions || []
      roles.value = d.roles || []
      loaded.value = true
      return true
    } catch {
      clearStoredToken()
      loaded.value = false
      return false
    }
  }

  function hasPerm(code?: string) {
    if (!code) return true
    if (permissions.value.includes('*:*:*') || roles.value.includes('SUPER_ADMIN')) return true
    return permissions.value.includes(code)
  }

  async function logout() {
    try {
      await request.post('/auth/logout')
    } catch {}
    clearStoredToken()
    user.value = null
    menus.value = []
    permissions.value = []
    roles.value = []
    loaded.value = false
  }

  return { user, menus, permissions, roles, loaded, login, fetchProfile, hasPerm, logout }
})
