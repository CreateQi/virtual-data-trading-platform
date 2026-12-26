import { createApp, h, ref, onErrorCaptured, onBeforeUnmount } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './style.css'
import Admin from './Admin.vue'

import { isForbidden, wasReported } from './api'

createApp({
  setup() {
    const generation = ref(0)
    function showLogin() {
      if (window.location.hash === '#/login') return
      window.history.replaceState(null, '', '#/login')
      generation.value++
    }
    window.addEventListener('admin-login-required', showLogin)
    onBeforeUnmount(() => window.removeEventListener('admin-login-required', showLogin))
    onErrorCaptured(error => {
      if (isForbidden(error) || wasReported(error)) return false
    })
    return () => h(Admin, { key: generation.value })
  }
}).use(ElementPlus).mount('#app')
