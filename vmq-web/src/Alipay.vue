<script setup>
import {onMounted} from 'vue'
const raw=location.search.slice(1).replace(/=$/,'')
let target=''
try {
  const url=new URL(raw.includes(':')?raw:decodeURIComponent(raw))
  if(url.protocol==='alipays:' || (['https:','http:'].includes(url.protocol) && (url.hostname==='alipay.com'||url.hostname.endsWith('.alipay.com'))))target=url.href
}catch{}
const embedded=/MicroMessenger|QQ\//i.test(navigator.userAgent)
onMounted(()=>{if(target&&!embedded)location.replace(target)})
</script>
<template><main class="card payment"><h1>支付宝付款</h1><p v-if="embedded">请通过右上角菜单在浏览器中打开。</p><a v-else-if="target" :href="target">打开支付宝</a><p v-else>付款地址无效</p></main></template>
