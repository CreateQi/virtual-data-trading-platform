<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from './api'
import { encryptPassword } from './encryptPassword'

const emit = defineEmits(['changed'])
const open = ref(false), busy = ref(false)
const current = ref(''), next = ref(''), confirmation = ref('')
function reset() {
  current.value = next.value = confirmation.value = ''
}
async function submit() {
  if (busy.value) return
  if (next.value !== confirmation.value) return ElMessage.error('两次输入的新密码不一致')
  const encoder = new TextEncoder()
  const oldBytes = encoder.encode(current.value), newBytes = encoder.encode(next.value)
  if (newBytes.length > 72) return ElMessage.error('新密码最多支持 72 字节')
  busy.value = true
  try {
    const { publicKey, challenge } = await api.get('/admin/login-key')
    const [currentPassword, newPassword] = await Promise.all([
      encryptPassword(oldBytes, publicKey, challenge + ':current'),
      encryptPassword(newBytes, publicKey, challenge + ':new')
    ])
    await api.post('/admin/password', { currentPassword, newPassword })
    reset()
    open.value = false
    ElMessage.success('密码已修改，请使用新密码登录')
    emit('changed')
  } catch (error) {
    if (!error.isAxiosError) ElMessage.error('密码加密失败，请刷新后重试')
  } finally {
    oldBytes.fill(0)
    newBytes.fill(0)
    busy.value = false
  }
}
</script>
<template>
  <button @click="open=true">修改密码</button>
  <el-dialog v-model="open" title="修改密码" width="min(420px, 92vw)" append-to-body
    :show-close="!busy" :close-on-click-modal="!busy" :close-on-press-escape="!busy" @closed="reset">
    <form class="stack" @submit.prevent="submit">
      <label>当前密码<input v-model="current" type="password" autocomplete="current-password" required></label>
      <label>新密码<input v-model="next" type="password" autocomplete="new-password" minlength="8" placeholder="至少 8 位" required></label>
      <label>确认新密码<input v-model="confirmation" type="password" autocomplete="new-password" required></label>
      <button class="primary" :disabled="busy">{{busy ? '正在保存…' : '保存新密码'}}</button>
    </form>
  </el-dialog>
</template>
