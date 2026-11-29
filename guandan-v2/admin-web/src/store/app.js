import { defineStore } from 'pinia'

const mq = window.matchMedia('(prefers-color-scheme: dark)')

export const useAppStore = defineStore('app', {
  state: () => ({
    theme: localStorage.getItem('gd-theme') || 'auto', // light | dark | auto(跟随系统)
    collapse: localStorage.getItem('gd-collapse') === '1',
    isDark: false
  }),
  actions: {
    initTheme() {
      this.apply()
      mq.addEventListener('change', () => this.theme === 'auto' && this.apply())
    },
    setTheme(t) { this.theme = t; localStorage.setItem('gd-theme', t); this.apply() },
    apply() {
      this.isDark = this.theme === 'dark' || (this.theme === 'auto' && mq.matches)
      document.documentElement.classList.toggle('dark', this.isDark)
    },
    toggleCollapse() { this.collapse = !this.collapse; localStorage.setItem('gd-collapse', this.collapse ? '1' : '0') }
  }
})
