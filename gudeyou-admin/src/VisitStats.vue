<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { api, date } from './api'

const stats = ref(null), failed = ref(false)
let timer, active = true
async function refresh() {
  try {
    const data = await api.get('/admin/stats/today')
    if (active) { stats.value = data; failed.value = false }
  } catch {
    if (active) failed.value = true
  } finally {
    if (active) timer = setTimeout(refresh, 60000)
  }
}
onMounted(refresh)
onBeforeUnmount(() => { active = false; clearTimeout(timer) })
</script>

<template>
  <section aria-label="今日访问统计" class="visit-stats">
    <div class="panel"><span>今日访客数（UV）</span><strong>{{stats?.uv ?? '—'}}</strong></div>
    <div class="panel"><span>今日页面浏览量（PV）</span><strong>{{stats?.pv ?? '—'}}</strong></div>
    <small>按北京时间统计<span v-if="stats"> · 最近更新 {{date(stats.updatedAt)}}</span><span v-if="failed"> · 更新失败，稍后重试</span></small>
  </section>
</template>

<style scoped>
.visit-stats {display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px 16px;margin-top:20px}
.visit-stats .panel {margin:0;padding:16px 20px}
.visit-stats strong {display:block;color:#146cce;font-size:28px;margin-top:4px}
.visit-stats small {grid-column:1/-1}
</style>
