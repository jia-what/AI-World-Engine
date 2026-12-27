import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus, { ElMessage } from 'element-plus'
import 'element-plus/dist/index.css'
import '@fontsource-variable/fraunces/opsz.css'
import '@fontsource-variable/noto-serif-sc'
import App from './App.vue'
import router from './router'
import './styles/main.css'
import './world/world.css'
import { onSessionExpired } from './api/http'
import { startSound } from './sound'
import { useAuthStore } from './stores/auth'

onSessionExpired(() => {
  useAuthStore().logout()
  // Pages report the failed request with the same words; grouping shows them once.
  ElMessage({ type: 'error', message: '登录已失效，请重新登录', grouping: true })
  void router.replace({ name: 'login', query: { redirect: router.currentRoute.value.fullPath } })
})

startSound(router)
createApp(App).use(createPinia()).use(router).use(ElementPlus).mount('#app')
