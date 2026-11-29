import { defineStore } from 'pinia'
import { ref } from 'vue'

export type H5ThemeMode = 'light' | 'dark' | 'system'
const KEY = 'zhiyi_gd_h5_theme'

export const useH5ThemeStore = defineStore('h5Theme', () => {
  const mode = ref<H5ThemeMode>((localStorage.getItem(KEY) as H5ThemeMode) || 'system')
  const isDark = ref(false)

  function apply() {
    let dark = false
    if (mode.value === 'dark') dark = true
    else if (mode.value === 'system') {
      dark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches
    }
    isDark.value = dark
    document.documentElement.classList.toggle('dark', dark)
    document.documentElement.classList.toggle('van-theme-dark', dark)
  }

  function setMode(m: H5ThemeMode) {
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
