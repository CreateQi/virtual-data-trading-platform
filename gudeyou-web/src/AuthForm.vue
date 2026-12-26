<script setup>
import { computed, onBeforeUnmount, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Message, Lock, View, Hide, Key, Back } from '@element-plus/icons-vue'
import { api, wasReported } from './api'

const route = useRoute(), router = useRouter()
const login = computed(() => route.path === '/login')
const register = computed(() => route.path === '/register')
const heading = computed(() => login.value ? '用户登录' : register.value ? '用户注册' : '找回密码')
const savedEmail = localStorage.getItem('gudeyou.rememberedEmail') || ''
const email = ref(login.value ? savedEmail : ''), password = ref(''), code = ref('')
const invalidCredentials = ref(false)
const remembered = ref(!!savedEmail), confirmPassword = ref(''), showPassword = ref(false)
const emailInput = ref(null), sending = ref(false), submitting = ref(false), seconds = ref(0)
let timer
onBeforeUnmount(() => clearInterval(timer))

function link(path) {
  return { path, query: route.query.redirect ? { redirect: route.query.redirect } : {} }
}
function destination() {
  const target = route.query.redirect
  if (typeof target !== 'string' || !/^\/(?!\/)/.test(target) || target.includes('\\')) return '/'
  const resolved = router.resolve(target)
  return resolved.matched.length && ['/', '/member', '/materials/:id', '/claim/:id', '/checkout/:number', '/help/:topic(support|terms|disclaimer)'].includes(resolved.matched[0].path) ? resolved.fullPath : '/'
}
async function sendCode() {
  if (sending.value || seconds.value || !emailInput.value.reportValidity()) return
  sending.value = true
  try {
    await api.post(register.value ? '/register/code' : '/reset/request', { email: email.value })
    ElMessage.success(register.value ? '验证码已发送，请查看邮箱' : '如邮箱已注册，重置码将发送至邮箱')
    seconds.value = 60
    timer = setInterval(() => { if (--seconds.value === 0) clearInterval(timer) }, 1000)
  } catch (error) {
    if (!wasReported(error)) throw error
  } finally { sending.value = false }
}
async function submit() {
  if (submitting.value) return
  if (register.value && (!confirmPassword.value || confirmPassword.value !== password.value)) {
    ElMessage.error('两次输入的密码不一致，请重新确认')
    return
  }
  submitting.value = true
  try {
    const credentials = { email: email.value, password: password.value }
    if (login.value) {
      invalidCredentials.value = false
      try {
        await api.post('/login', credentials)
      } catch (error) {
        if (!error.isAxiosError) throw error
        invalidCredentials.value = error.response?.status === 401 &&
          credentials.email === email.value && credentials.password === password.value
        return
      }
      if (remembered.value) localStorage.setItem('gudeyou.rememberedEmail', email.value)
      else localStorage.removeItem('gudeyou.rememberedEmail')
    } else if (register.value) {
      await api.post('/register', { ...credentials, code: code.value })
    } else {
      await api.post('/reset/confirm', { ...credentials, token: code.value })
      ElMessage.success('密码已更新，请重新登录')
      await router.replace(link('/login'))
      return
    }
    await router.replace(destination())
  } catch (error) {
    if (!wasReported(error)) throw error
  } finally { submitting.value = false }
}
</script>
<template>
  <section class="auth-layout">
    <router-link class="return-home" to="/"><Back/>返回首页</router-link>
    <article class="auth-card">
      <header><strong>GOOD游戏素材库</strong><h1>{{ heading }}</h1>
        <p>{{ login ? '登录后继续浏览素材和管理会员订单。' : register ? '使用邮箱注册账号并完成验证。' : '通过注册邮箱设置新密码。' }}</p></header>
      <form @submit.prevent="submit">
        <label><span><Message/>邮箱</span><input ref="emailInput" required v-model.trim="email" @input="invalidCredentials=false" type="email" autocomplete="email" placeholder="请输入邮箱"></label>
        <div class="password-field"><label for="auth-password"><span><Lock/>{{ login || register ? '密码' : '新密码' }}</span></label>
          <div><input id="auth-password" v-model="password" @input="invalidCredentials=false" :aria-invalid="invalidCredentials" :aria-describedby="invalidCredentials ? 'login-error' : undefined" required :minlength="login ? 1 : 8" :type="showPassword ? 'text' : 'password'" :autocomplete="login ? 'current-password' : 'new-password'" :placeholder="login ? '请输入密码' : '设置密码（至少 8 位）'">
          <button type="button" class="eye" :aria-label="showPassword?'隐藏密码':'显示密码'" @click="showPassword=!showPassword"><component :is="showPassword?Hide:View"/></button></div>
          <p v-if="invalidCredentials" id="login-error" role="alert">邮箱或密码错误</p>
        </div>
        <div v-if="register" class="password-field"><label for="auth-confirm"><span><Lock/>确认密码</span></label>
          <div><input id="auth-confirm" v-model="confirmPassword" required minlength="8" type="password" autocomplete="new-password" placeholder="请再次输入密码"></div>
        </div>
        <template v-if="!login"><div><label for="auth-code"><span><Key/>{{register?'邮箱验证码':'邮件重置码'}}</span></label>
          <div class="code-row"><input id="auth-code" required v-model.trim="code" autocomplete="one-time-code" :inputmode="register?'numeric':'text'" :pattern="register?'[0-9]{6}':undefined" placeholder="输入邮件中的验证码"><button type="button" :disabled="sending || seconds>0" @click="sendCode">{{seconds ? seconds+' 秒后重发' : '发送验证码'}}</button></div></div></template>
        <div v-if="login" class="auth-options">
          <label><input v-model="remembered" type="checkbox">记住邮箱</label>
          <div class="auth-links-group">
            <router-link to="/help/terms">用户协议</router-link>
            <router-link :to="link('/forgot-password')">忘记密码？</router-link>
          </div>
        </div>
        <button class="auth-submit" :disabled="submitting">{{login?'登录':register?'创建账号':'重设密码'}}</button>
      </form>
      <div class="switch-auth">{{login?'还没有账号？':register?'已有账号？':''}} <router-link :to="link(login?'/register':'/login')">{{login?'立即注册':'返回登录'}}</router-link></div>
    </article>
  </section>
</template>
<style scoped>
.auth-layout {width:min(512px,100%);margin:0 auto 64px}
.return-home,.auth-card label span,.auth-options,.auth-options label {display:flex;align-items:center;gap:7px}
.auth-layout svg {width:16px;height:16px;flex:none}
.auth-layout .return-home {width:fit-content;margin:0 0 18px 16px;font-size:13px;color:#626c7a}
.auth-card {padding:34px 36px 26px;border:1px solid #dedee3;border-radius:24px;background:white;box-shadow:0 20px 50px #344b6512}
header{text-align:center;margin-bottom:30px}
header strong{font-size:12px;letter-spacing:.22em;color:#0075df}
h1{font-size:30px;line-height:1.3;margin:9px 0 4px}
p,.switch-auth,.auth-options {font-size:14px;color:#636773}
p{margin:0}.auth-card form{display:grid;gap:20px}
.auth-card label{font-size:13px;color:#505560}
.auth-card input:not([type=checkbox]) {width:100%;min-width:0;height:45px;border:1px solid #dbdce0;border-radius:12px;padding:0 13px;box-shadow:0 4px 14px #18243007}
.auth-card input:focus-visible {outline:2px solid #77b9ff;outline-offset:2px}
.auth-card input[type=checkbox]{width:16px;height:16px;accent-color:#0077eb}
.password-field>div,.code-row {position:relative;margin-top:8px}
.password-field input{padding-right:45px!important}.eye{position:absolute;right:2px;top:2px;height:41px;background:none;border:0;color:#6a7079}
.code-row {display:flex;gap:8px}.code-row button{white-space:nowrap;background:#f2f3f5;border:0}
.auth-options {justify-content:space-between;flex-wrap:wrap}
.auth-links-group {display:flex;align-items:center;gap:12px}
.auth-submit {background:#0074e5;color:white;border:0;padding:12px;font-weight:650;border-radius:12px}
#login-error{margin-top:6px;font-size:13px;color:#b42318}
.switch-auth{text-align:center;margin-top:24px}.switch-auth a{font-weight:600}
@media(max-width:550px){.auth-card{padding:28px 22px}}
</style>
<style>
body:has(.auth-layout){background:radial-gradient(ellipse at top center,#d4e4f5 0%,#eaf0f7 40%,#f5f5f7 78%) fixed}
</style>
