import { defineStore } from 'pinia'
import { ref } from 'vue'
import request, { clearH5Token, getH5Token, setH5Token } from '@/utils/request'

export const useH5AuthStore = defineStore('h5Auth', () => {
  const user = ref<any>(null)
  const loggedIn = ref(false)

  async function fetchMe() {
    if (!getH5Token()) {
      user.value = null
      loggedIn.value = false
      return false
    }
    try {
      const res: any = await request.get('/auth/me')
      user.value = res.data?.user || null
      loggedIn.value = Boolean(user.value)
      return loggedIn.value
    } catch {
      clearH5Token()
      user.value = null
      loggedIn.value = false
      return false
    }
  }

  async function login(payload: any) {
    const res: any = await request.post('/auth/login', payload)
    setH5Token(res.data.token, Boolean(payload.rememberLogin), res.data.expireSeconds)
    user.value = res.data.user
    loggedIn.value = true
    return res.data
  }

  async function register(payload: any) {
    const res: any = await request.post('/auth/register', payload)
    setH5Token(res.data.token, true, 30 * 24 * 3600)
    user.value = res.data.user
    loggedIn.value = true
    return res
  }

  async function logout() {
    try { await request.post('/auth/logout') } catch {}
    clearH5Token()
    user.value = null
    loggedIn.value = false
  }

  return { user, loggedIn, fetchMe, login, register, logout }
})
