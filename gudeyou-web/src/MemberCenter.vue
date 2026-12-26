<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Avatar } from '@element-plus/icons-vue'
import { api,date,money,yes } from './api'
const props=defineProps({me:Object,records:Object})
const router=useRouter()
const identity=computed(()=>props.me.id ? (yes(props.me.vip)?'VIP会员':'普通会员') : '游客')
const plans=ref([]), selected=ref(null), choosing=ref(false), busy=ref(false)
async function choosePlan(){
  if(busy.value)return
  busy.value=true
  try {
    plans.value=await api.get('/plans')
    if(!plans.value.length){ElMessage.info('暂无可开通的会员套餐');return}
    selected.value=plans.value[0].id
    choosing.value=true
  } finally {busy.value=false}
}
async function checkout(){
  if(busy.value)return
  busy.value=true
  try {
    const order=await api.post('/orders',{plan:selected.value})
    choosing.value=false
    await router.push('/checkout/'+order.number)
  } finally {busy.value=false}
}
const emit=defineEmits(['page','refresh','login'])
async function removeOrder(number){
  try {await ElMessageBox.confirm('从商品记录中移除这笔待付款订单？','删除记录',{confirmButtonText:'删除',cancelButtonText:'取消'})}
  catch{return}
  await api.post('/member/purchases/'+number+'/hide')
  emit('refresh')
}
</script>
<template>
  <section class="member-profile">
    <div class="avatar"><el-avatar :size="84" :icon="Avatar"/><span class="identity">{{identity}}</span></div>
    <div><h1>{{me.email||'会员中心'}}</h1>
      <div class="member-actions"><span>{{identity}}</span>
        <button v-if="!me.id" @click="emit('login')">登录</button>
      </div><small v-if="yes(me.vip)">有效至 {{date(me.expires_at)}}</small>
    </div>
  </section>
  <el-dialog v-model="choosing" title="开通VIP" width="min(420px, 92vw)">
    <form class="stack" @submit.prevent="checkout">
      <label>选择套餐<select v-model="selected"><option v-for="p in plans" :key="p.id" :value="p.id">{{p.name}} · {{p.days}} 天 · ¥{{money(p.cents)}}</option></select></label>
      <button class="primary" :disabled="busy">前往支付</button>
    </form>
  </el-dialog>
  <section class="panel purchases"><h2>已购商品</h2>
    <div class="records"><table><thead><tr><th>图片</th><th>商品</th><th>订单号 / 时间</th><th>提货</th><th>操作</th></tr></thead>
    <tbody><tr v-for="o in records.items" :key="o.number">
      <td><img v-if="o.cover" :src="o.cover" alt="" loading="lazy"><span v-else class="thumb">{{o.material_id?'视频':'VIP'}}</span></td>
      <td><router-link :to="o.material_id && yes(o.published)?'/materials/'+o.material_id:'/checkout/'+o.number">{{o.title||o.plan_name}}</router-link><small>¥{{money(o.cents)}} × 1 · {{o.material_id?'标配':o.days+' 天'}}</small></td>
      <td>{{o.number}}<small>{{date(o.created)}}</small></td>
      <td>{{o.state==='PENDING'?'未付款':o.material_id?(yes(o.published)?'可提货':'已下架'):'会员已开通'}}</td>
      <td><div class="member-actions" v-if="o.state==='PENDING'"><router-link :to="'/checkout/'+o.number">付款</router-link><button @click="removeOrder(o.number)">删除</button></div>
      <router-link v-else-if="o.material_id && yes(o.published)" :to="'/claim/'+o.material_id">获取链接</router-link><router-link v-else :to="'/checkout/'+o.number">查看订单</router-link></td>
    </tr></tbody></table></div>
    <p v-if="!records.total">{{me.id?'暂无购买记录':'登录后可查看购买记录'}}</p>
    <div v-else class="purchase-pages"><span>总共 {{records.total}} 条</span><el-pagination layout="prev, pager, next" :current-page="records.page" :page-size="10" :total="records.total" @current-change="emit('page',$event)"/></div>
  </section>
</template>
<style scoped>
.purchase-pages{display:flex;justify-content:center;align-items:center;flex-wrap:wrap;gap:10px;margin-top:20px;font-size:14px}.purchase-pages .el-pagination{margin:0}
.member-profile{display:flex;align-items:center;gap:24px;padding:30px clamp(20px,5vw,64px);border-radius:16px;background:linear-gradient(110deg,#f0d9eb,#e3eafb 54%,#c4e4f2);margin-bottom:24px}
.avatar,.thumb{display:grid;place-items:center;background:#e3edfc;color:#286aaa;font-weight:700}
.avatar{position:relative;flex:none;border-radius:50%}
.avatar :deep(.el-avatar){background:linear-gradient(145deg,#89b5e7,#dcecfb);color:#35689c;font-size:60px}
.identity{position:absolute;right:-5px;top:0;padding:1px 7px;border-radius:12px;background:#f5ac48;color:#36230a;font-size:11px;white-space:nowrap}
.member-actions .open-vip{background:#197fa1;color:white;border:0;border-radius:5px;padding:2px 8px}
h1,h2{margin:0 0 12px}.member-profile h1{font-size:22px;overflow-wrap:anywhere}
.member-actions{display:flex;align-items:center;gap:10px}.member-actions button{font-size:13px;padding:3px 8px}
.purchases{margin-bottom:28px}.records{overflow:auto}.records table{width:100%;border-collapse:collapse;font-size:14px;text-align:left}
.records td,.records th{padding:12px;border-bottom:1px solid #e4e8ed}.records th{background:#f6f8fb;white-space:nowrap}
.records small{display:block;margin-top:5px}.records img,.thumb{width:56px;height:56px;object-fit:cover;border-radius:8px}
</style>
