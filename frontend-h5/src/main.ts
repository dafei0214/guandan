import { createApp } from 'vue'
import { createPinia } from 'pinia'
import Vant from 'vant'
import App from './App.vue'
import router from './router'
import { useH5ThemeStore } from './stores/theme'
import './styles/apple-ios.css'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(Vant)
useH5ThemeStore().init()
app.mount('#app')
