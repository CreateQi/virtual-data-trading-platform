import { createApp, h, onErrorCaptured } from 'vue'
import { createRouter, createWebHistory, RouterView, START_LOCATION } from 'vue-router'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './style.css'
import Portal from './Portal.vue'
import { wasReported } from './api'

const paths = ['/', '/materials/:id', '/claim/:id', '/login', '/register', '/forgot-password', '/member', '/checkout/:number', '/help/:topic(support|terms|disclaimer)']
const router = createRouter({ history: createWebHistory(), routes: [
  ...paths.map(path => ({ path, component: Portal })), { path: '/help/:unknown', redirect: '/' }
] })
router.afterEach((to, from, failure) => {
  if (failure || !to.matched.length || (from !== START_LOCATION && to.path === from.path)) return
  try {
    if (!/(?:^|; *)gd_visitor=[0-9a-f]{32}(?:;|$)/.test(document.cookie)) {
      const bytes = crypto.getRandomValues(new Uint8Array(16))
      const id = Array.from(bytes, byte => byte.toString(16).padStart(2, '0')).join('')
      document.cookie = 'gd_visitor=' + id + '; Max-Age=31536000; Path=/; SameSite=Lax' +
        (location.protocol === 'https:' ? '; Secure' : '')
    }
    void fetch('/api/visits', { method: 'POST', headers: { 'X-Gudeyou-Client': 'web' }, keepalive: true }).catch(() => {})
  } catch {
    // Browsing still works when the browser blocks visitor cookies.
  }
})
createApp({
  setup() {
    onErrorCaptured(error => { if (wasReported(error)) return false })
    return () => h(RouterView)
  }
}).use(router).use(ElementPlus).mount('#app')
