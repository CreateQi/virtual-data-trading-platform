import axios from 'axios'
import { ElMessage } from 'element-plus'
const reportedErrors = new WeakSet()
export const wasReported = error => reportedErrors.has(error)
export function responseMessage(error) {
  const data = error.response?.data
  const message = [data?.message, data?.msg].find(value => typeof value === 'string' && value.trim())?.trim()
  if (!message || /^(?:no message available|internal server error|bad gateway|service unavailable|gateway timeout)$/i.test(message)) return '系统异常'
  return message
}
export const api = axios.create({ baseURL: '/api', headers: { 'X-Gudeyou-Client': 'web' } })
api.interceptors.response.use(response => response.data, error => {
  if (error.config?.url === '/login' && error.response?.status === 401) return Promise.reject(error)
  reportedErrors.add(error)
  ElMessage.error(responseMessage(error))
  return Promise.reject(error)
})
export const money = cents => (Number(cents) / 100).toFixed(2)
const shanghaiTime = new Intl.DateTimeFormat('zh-CN', {
  timeZone: 'Asia/Shanghai', year: 'numeric', month: '2-digit', day: '2-digit',
  hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h23'
})
export function date(value) {
  if (!value) return '—'
  // MySQL DATETIME values can arrive as local ISO strings without an offset.
  const local = typeof value === 'string' && /^\d{4}-\d{2}-\d{2}[T ]\d{2}:\d{2}(?::\d{2}(?:\.\d+)?)?$/.test(value)
  const instant = new Date(local ? value.replace(' ', 'T') + '+08:00' : value)
  return Number.isNaN(instant.getTime()) ? '—' : shanghaiTime.format(instant)
}
export const yes = value => value === true || Number(value) === 1
export async function copy(text) {
  try { await navigator.clipboard.writeText(text); ElMessage.success('已复制') }
  catch { ElMessage.info('请选中文字后复制') }
}
