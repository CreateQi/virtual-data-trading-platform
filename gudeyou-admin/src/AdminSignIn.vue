<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { encryptPassword } from './encryptPassword'
import { api } from './api'

defineProps({ storefrontUrl: String, logo: String })
const emit = defineEmits(['authenticated', 'logo-error'])
const username = ref(''), password = ref(''), visible = ref(false), busy = ref(false)

async function signIn() {
  if (busy.value) return
  const encoder = new TextEncoder()
  const bytes = encoder.encode(password.value)
  if (bytes.length > 72) return ElMessage.error('密码最多支持 72 字节')
  busy.value = true
  try {
    const { publicKey, challenge } = await api.get('/admin/login-key')
    const encryptedPassword = await encryptPassword(bytes, publicKey, challenge)
    await api.post('/admin/login', {
      username: username.value.trim(),
      encryptedPassword
    })
    password.value = ''
    emit('authenticated')
  } catch (error) {
    if (!error.isAxiosError) ElMessage.error('密码加密失败，请刷新后重试')
  } finally {
    bytes.fill(0)
    busy.value = false
  }
}
</script>
<template>
  <div class="login-page">
    <header class="login-bar"><div><a class="brand" :href="storefrontUrl"><img class="brand-image" :src="logo" alt="GOOD游戏素材库首页" @error="emit('logo-error')"></a><span>管理后台</span></div></header>
    <main class="login-wrap">
      <a class="back" :href="storefrontUrl">← 返回用户端</a>
      <section class="login-card">
        <header><img class="brand-image" :src="logo" alt="GOOD游戏素材库" @error="emit('logo-error')"><h1>管理员登录</h1></header>
        <form class="stack" @submit.prevent="signIn">
          <label>用户名<input v-model.trim="username" autocomplete="username" required maxlength="80" placeholder="请输入管理员用户名"></label>
          <label for="admin-password">密码</label>
          <div class="password-box"><input id="admin-password" v-model="password" :type="visible?'text':'password'" autocomplete="current-password" required placeholder="请输入密码">
            <button type="button" :aria-pressed="visible" @click="visible=!visible">{{visible?'隐藏':'显示'}}</button></div>
          <button class="primary" :disabled="busy">{{busy?'正在登录…':'登录'}}</button>
        </form>
      </section>
    </main>
  </div>
</template>
