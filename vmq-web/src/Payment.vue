<script setup>
import {ref,onMounted,onUnmounted,computed} from 'vue'
import {request,qr,date} from './api'
const order=ref(null),message=ref(''),now=ref(Date.now()),done=ref(false)
const orderId=new URLSearchParams(location.search).get('orderId')
const seconds=computed(()=>order.value?Math.max(0,Math.ceil((Number(order.value.date)+order.value.timeOut*60000-now.value)/1000)):0)
let pollTimer,clock,closed=false
async function poll(){
  try{
    const result=await request('checkOrder',{orderId})
    done.value=true;message.value='支付成功'
    if(result.data && !result.data.startsWith('?')){
      const url=new URL(result.data,location.origin)
      if(['http:','https:'].includes(url.protocol))location.assign(url.href)
    }
  }catch(e){
    if(e.message==='订单已过期'||seconds.value===0){done.value=true;message.value='订单已过期';return}
    message.value=e.message==='订单未支付'?'':e.message
    if(!closed)pollTimer=setTimeout(poll,1500)
  }
}
onMounted(async()=>{
  try{order.value=(await request('getOrder',{orderId:orderId||''})).data;clock=setInterval(()=>now.value=Date.now(),1000);await poll()}
  catch(e){message.value=e.message}
})
onUnmounted(()=>{closed=true;clearTimeout(pollTimer);clearInterval(clock)})
</script>
<template><main class="card payment"><h1>{{order?(order.payType==1?'微信':'支付宝')+'扫码支付':'扫码支付'}}</h1><template v-if="order"><p>商户单号　{{order.payId}}</p><p>创建时间　{{date(order.date)}}</p><strong>￥{{order.reallyPrice}}</strong><template v-if="!done && seconds && order.state===0"><img :src="qr(order.payUrl)" alt="付款二维码"><p>{{order.isAuto==1?'扫码后请准确输入上述金额':'扫描二维码完成支付'}}</p><small>剩余 {{Math.floor(seconds/60)}} 分 {{seconds%60}} 秒</small></template></template><p role="status">{{message}}</p></main></template>
