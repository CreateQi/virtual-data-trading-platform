<script setup>
import {ref,onMounted,onUnmounted,onErrorCaptured} from 'vue'
import {request} from './api'
import Settings from './Settings.vue'
import Records from './Records.vue'
import ApiDoc from './ApiDoc.vue'
const pages = {main:'首页',setting:'系统设置',jk:'监控端设置',wxqrcodelist:'微信二维码',zfbqrcodelist:'支付宝二维码',orderlist:'订单列表',api:'API 说明'}
const aliases = {addwxqrcode:'wxqrcodelist',addzfbqrcode:'zfbqrcodelist'}
function pageName(){
  const name=location.hash.slice(1) || location.pathname.split('/').pop().replace('.html','')
  return aliases[name] || (name in pages ? name : 'main')
}
const page=ref(pageName()), active=ref(false), ready=ref(false), error=ref(''), busy=ref(false)
const user=ref(''), pass=ref(''), stats=ref({})
const labels={todayOrder:'今日订单',todaySuccessOrder:'今日成功订单',todayCloseOrder:'今日关闭订单',todayMoney:'今日收款',countOrder:'累计订单',countMoney:'累计收款'}
async function refresh(){stats.value=(await request('admin/getMain')).data}
async function navigate(){page.value=pageName();error.value='';if(active.value && page.value==='main')try{await refresh()}catch(e){error.value=e.message}}
async function logout(){await request('admin/logout');active.value=false;error.value=''}
function expired(){active.value=false}
async function login(){
  busy.value=true;error.value=''
  try{await request('login',{user:user.value,pass:pass.value});pass.value='';await refresh();active.value=true}
  catch(e){error.value=e.message}finally{busy.value=false}
}
onMounted(async()=>{
  window.addEventListener('hashchange',navigate);window.addEventListener('session-ended',expired)
  try{await refresh();active.value=true}catch(e){if(e.message!=='未登录')error.value=e.message}finally{ready.value=true}
})
onUnmounted(()=>{window.removeEventListener('hashchange',navigate);window.removeEventListener('session-ended',expired)})
onErrorCaptured(e=>{error.value=e.message;return false})
</script>
<template>
  <main v-if="ready && !active" class="login-page">
    <form class="card login" @submit.prevent="login">
      <img class="brand" src="/good-you-logo.png" alt="GOOD游">
      <h1>V免签管理登录</h1>
      <el-alert v-if="error" :title="error" type="error" :closable="false"/>
      <label>账号<el-input v-model="user" size="large" required autocomplete="username"/></label>
      <label>密码<el-input v-model="pass" size="large" required type="password" show-password autocomplete="current-password"/></label>
      <el-button type="primary" size="large" native-type="submit" :loading="busy">登录</el-button>
    </form>
  </main>
  <div v-else-if="ready" class="workspace">
    <aside><img class="brand" src="/good-you-logo.png" alt="GOOD游"><small>V免签支付管理后台</small>
      <nav aria-label="管理导航"><a v-for="(label,key) in pages" :key="key" :href="'#'+key" :aria-current="page===key?'page':undefined">{{label}}</a>
        <el-button text @click="logout">退出登录</el-button>
      </nav>
    </aside>
    <main class="content">
      <div class="crumb">管理后台 / {{pages[page]}}</div>
      <el-alert v-if="error" :title="error" type="error" :closable="false"/>
      <div v-if="page==='main'" class="metrics">
        <article v-for="(label,key) in labels" :key="key" class="card"><small>{{label}}</small><strong>{{stats[key] ?? '—'}}<span v-if="key.endsWith('Money')"> 元</span></strong></article>
      </div>
      <section v-else class="card">
        <Settings v-if="['setting','jk'].includes(page)" :key="page" :monitor="page==='jk'"/>
        <ApiDoc v-else-if="page==='api'"/>
        <Records v-else :key="page" :page-name="page"/>
      </section>
    </main>
  </div>
</template>
