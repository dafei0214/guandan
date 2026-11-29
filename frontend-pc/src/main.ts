import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'
import { useAuthStore } from './stores/auth'
import { useThemeStore } from './stores/theme'
import './styles/theme.css'

const app = createApp(App)
const pinia = createPinia()
app.use(pinia)
app.use(router)
app.use(ElementPlus, { locale: zhCn, size: 'small' })

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

// 按钮级细粒度权限指令 v-perm="'base:add'"
app.directive('perm', {
  mounted(el, binding) {
    const auth = useAuthStore()
    if (binding.value && !auth.hasPerm(binding.value)) {
      el.parentNode?.removeChild(el)
    }
  }
})

useThemeStore().init()
app.mount('#app')
