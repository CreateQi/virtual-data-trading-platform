<script setup>
import { computed, onMounted, onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import QRCode from 'qrcode'
import { api, copy, money, responseMessage } from './api'

const props = defineProps({ order: { type: Object, required: true } })
const router = useRouter()
const order = props.order
const endpoint = '/orders/' + order.number
const alipay = order.payment_method === 'ALIPAY'
const channel = alipay ? '支付宝' : '微信'
const phase = ref('loading'), image = ref(''), actual = ref(order.cents)
const expires = ref(0), now = ref(Date.now()), message = ref('')
const seconds = computed(() => Math.max(0, Math.ceil((expires.value - now.value) / 1000)))
let active = true, clock, poll

function schedule() {
  if (active) poll = setTimeout(check, 4000)
}
function delivered() {
  if (active) router.replace('/claim/' + order.material_id)
}
async function open() {
  clearTimeout(poll)
  phase.value = 'loading'
  message.value = ''
  try {
    const payment = await api.post(endpoint + '/vmq')
    if (!active) return
    if (payment.state === 'PAID') return delivered()
    const src = await QRCode.toDataURL(payment.codeUrl, { width: 320, margin: 4 })
    if (!active) return
    actual.value = payment.actualCents ?? order.cents
    expires.value = Number(payment.expiresAt)
    now.value = Date.now()
    image.value = src
    phase.value = 'scan'
    schedule()
  } catch (e) {
    if (!active) return
    phase.value = 'error'
    message.value = responseMessage(e)
  }
}
async function check() {
  try {
    const status = await api.post(endpoint + '/vmq/status')
    if (!active) return
    if (status.state === 'PAID') return delivered()
    if (status.state === 'EXPIRED') {
      phase.value = 'expired'
      return
    }
    message.value = ''
  } catch (e) {
    if (!active) return
    phase.value = 'checkError'
    message.value = responseMessage(e)
    return
  }
  phase.value = 'scan'
  schedule()
}
function retryCheck() {
  phase.value = 'checking'
  check()
}
onMounted(() => {
  if (order.state === 'PAID') return delivered()
  clock = setInterval(() => { now.value = Date.now() }, 1000)
  open()
})
onBeforeUnmount(() => { active = false; clearInterval(clock); clearTimeout(poll) })
</script>

<template>
  <section class="payment panel" aria-labelledby="payment-heading">
    <header><h1 id="payment-heading">{{channel}}扫码支付</h1><p>{{order.title}}</p></header>
    <div class="number">订单号 {{order.number}} <button @click="copy(order.number)">复制</button></div>
    <template v-if="phase==='scan' && seconds">
      <p class="amount">{{money(actual)}} <small>元</small></p>
      <img class="qr" :src="image" :alt="channel+'收款二维码'">
      <p>支付剩余时间 <strong>{{Math.floor(seconds/60)}}分 {{seconds%60}}秒</strong></p>
      <p class="notice-text">请用{{channel}}扫码，按 <b>{{money(actual)}} 元</b> 付款，切勿少付或者多付，以免下单失败！！</p>
      <small role="status"><span class="payment-spinner" aria-hidden="true"></span>等待到账确认，确认后自动打开发货内容。</small>
    </template>
    <p v-else-if="phase==='loading'" role="status"><span class="payment-spinner" aria-hidden="true"></span>正在获取付款码…</p>
    <div v-else-if="phase==='error' || phase==='expired'" role="status">
      <p>{{phase==='expired'?'付款码已过期，请重新获取。':message}}</p>
      <button class="primary" @click="open">重新获取付款码</button>
    </div>
    <div v-else-if="phase==='checkError'" role="status">
      <p>{{message}}</p><button @click="retryCheck">查询支付结果</button>
    </div>
    <p v-else role="status"><span class="payment-spinner" aria-hidden="true"></span>正在确认订单状态，请勿重复付款。</p>
    <div class="links"><router-link to="/member">我的订单</router-link><router-link to="/help/support">联系客服</router-link></div>
  </section>
</template>

<style scoped>
.payment{max-width:1100px;margin:0 auto;text-align:center;padding:32px clamp(16px,4vw,48px);color:#364152}
.payment header{border-bottom:1px solid #e7eaf0;padding-bottom:14px;margin-bottom:18px}
.payment h1{font-size:22px;margin:0}.payment header p{margin:8px 0 0}
.number{display:inline-block;background:#f5f7fa;padding:8px 12px;border-radius:8px;font-size:13px;overflow-wrap:anywhere}
.number button{padding:0 4px;color:#176acb;border:0;background:transparent}
.payment .amount{color:#176acb;font-size:30px;font-weight:650;margin:18px 0 0}
.amount small{font-size:15px}.qr{display:block;width:min(300px,100%);height:auto;margin:0 auto}
.payment strong{color:#176acb}.notice-text{color:#b43c33}.links{margin-top:26px;display:flex;justify-content:center;gap:20px;font-size:13px}
</style>
