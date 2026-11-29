import { defineStore } from 'pinia'
const mq = window.matchMedia('(prefers-color-scheme: dark)')
export const useAppStore = defineStore('app', {
  state: () => ({ theme: localStorage.getItem('gd-h5-theme') || 'auto', isDark: false }),
  actions: {
    initTheme() { this.apply(); mq.addEventListener('change', () => this.theme === 'auto' && this.apply()) },
    setTheme(t) { this.theme = t; localStorage.setItem('gd-h5-theme', t); this.apply() },
    apply() {
      this.isDark = this.theme === 'dark' || (this.theme === 'auto' && mq.matches)
      document.documentElement.classList.toggle('dark', this.isDark)
      document.documentElement.classList.toggle('van-theme-dark', this.isDark)
    }
  }
})
