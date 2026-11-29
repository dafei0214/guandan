import { defineStore } from 'pinia'
import { ref } from 'vue'

export type ThemeMode = 'light' | 'dark' | 'system'
const KEY = 'zhiyi_gd_pc_theme'

export const useThemeStore = defineStore('theme', () => {
  const mode = ref<ThemeMode>((localStorage.getItem(KEY) as ThemeMode) || 'light')
  const isDark = ref(false)

  function apply() {
    let dark = false
    if (mode.value === 'dark') {
      dark = true
    } else if (mode.value === 'system') {
      dark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches
    }
    isDark.value = dark
    document.documentElement.classList.toggle('dark', dark)
  }

  function setMode(m: ThemeMode) {
    mode.value = m
    localStorage.setItem(KEY, m)
    apply()
  }

  function init() {
    apply()
    if (window.matchMedia) {
      window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
        if (mode.value === 'system') apply()
      })
    }
  }

  return { mode, isDark, setMode, init }
})
