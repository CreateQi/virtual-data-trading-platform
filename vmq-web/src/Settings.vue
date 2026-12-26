<script setup>
import {ref,onMounted,computed} from 'vue'
import {request,qr,decode,date} from './api'
defineProps({monitor:Boolean})
const data=ref(null), message=ref(''), busy=ref(false)
const fields={user:'后台账号',pass:'后台密码',close:'订单有效期（分钟）',notifyUrl:'异步回调',returnUrl:'同步回调',key:'通讯密钥'}
const codes={wxpay:'微信收款码',zfbpay:'支付宝收款码'}
const binding=computed(()=>location.host+'/'+data.value.key)
onMounted(async()=>{data.value=(await request('admin/getSettings')).data})
async function upload(event,key){
  const file=event.target.files[0];if(!file)return
  busy.value=true
  try{data.value[key]=await decode(file);message.value='识别成功，请保存设置'}finally{busy.value=false}
}
async function save(){
  busy.value=true
  try{await request('admin/saveSetting',Object.fromEntries([...Object.keys(fields),...Object.keys(codes),'payQf'].map(k=>[k,data.value[k]??''])));message.value='设置已保存'}finally{busy.value=false}
}
</script>
<template>
  <template v-if="data">
    <div v-if="monitor">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="监控状态">{{ {'-1':'未绑定','0':'已掉线','1':'运行正常'}[data.jkstate] }}</el-descriptions-item>
        <el-descriptions-item label="最后心跳">{{date(data.lastheart)}}</el-descriptions-item>
        <el-descriptions-item label="最后收款">{{date(data.lastpay)}}</el-descriptions-item>
        <el-descriptions-item label="监控端绑定地址">{{binding}}</el-descriptions-item>
      </el-descriptions>
      <img :src="qr(binding)" alt="监控端绑定二维码">
    </div>
    <el-form v-else label-position="top" :disabled="busy" @submit.prevent="save">
      <el-form-item v-for="(label,key) in fields" :key="key" :label="label">
        <el-input v-model="data[key]" :required="['user','pass','close','key'].includes(key)" :type="key==='close'?'number':key==='pass'?'password':'text'" min="1"/>
      </el-form-item>
      <el-form-item label="金额区分方式"><el-select v-model="data.payQf"><el-option value="1" label="金额递增"/><el-option value="2" label="金额递减"/></el-select></el-form-item>
      <el-form-item v-for="(label,key) in codes" :key="key" :label="label">
        <input type="file" accept="image/*" :disabled="busy" @change="upload($event,key)">
        <img v-if="data[key]" class="preview" :src="qr(data[key])" :alt="label">
      </el-form-item>
      <el-button type="primary" native-type="submit" :loading="busy">保存设置</el-button>
      <p v-if="message" role="status">{{message}}</p>
    </el-form>
  </template>
</template>
