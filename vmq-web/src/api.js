export async function request(path, params = {}, paged = false) {
  const body = params instanceof FormData ? params : new URLSearchParams(params)
  const response = await fetch('/vmq-api/' + path, {method:'POST', body, cache:'no-store'})
  if (!response.ok) throw new Error('服务请求失败（' + response.status + '）')
  const result = await response.json()
  if (result.code !== (paged ? 0 : 1)) {
    if (result.msg === '未登录') window.dispatchEvent(new Event('session-ended'))
    throw new Error(result.msg || '操作失败')
  }
  return result
}
export const qr = value => '/vmq-api/enQrcode?url=' + encodeURIComponent(value)
export const date = value => Number(value) ? new Date(Number(value)).toLocaleString('zh-CN') : '—'
export async function decode(file) {
  const form = new FormData()
  form.append('file', file)
  const result = await request('deQrcode2', form)
  if (!result.data) throw new Error('无法识别二维码')
  return result.data
}
