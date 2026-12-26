<script setup>
import {ref,computed,onMounted} from 'vue'
import {ElMessageBox} from 'element-plus'
import {request,decode,qr,date} from './api'
const props=defineProps({pageName:String})
const orders=props.pageName==='orderlist', channel=props.pageName==='wxqrcodelist'?1:2
const rows=ref([]),page=ref(1),count=ref(0),state=ref(''),type=ref(''),detail=ref(null),busy=ref(false),pending=ref([])
const states={'-1':'过期',0:'待支付',1:'完成',2:'通知失败'}
const stateTagTypes = {'-1':'info', 0:'warning', 1:'success', 2:'danger'}
const pages=computed(()=>Math.max(1,Math.ceil(count.value/10)))
async function load(n=1){
  const params={page:n,limit:10}
  if(!orders)params.type=channel
  if(orders && type.value!=='')params.type=type.value
  if(orders && state.value!=='')params.state=state.value
  const result=await request('admin/'+(orders?'getOrders':'getPayQrcodes'),params,true)
  count.value=result.count
  if(n>pages.value)return load(pages.value)
  rows.value=result.data;page.value=n
}
onMounted(()=>load())
async function operate(action,label,id){
  try {
    await ElMessageBox.confirm('确定'+label+'？','操作确认',{type:'warning',confirmButtonText:'确定',cancelButtonText:'取消'})
  } catch { return }
  busy.value=true
  try{await request('admin/'+action,id==null?{}:{id});detail.value=null;await load(page.value)}finally{busy.value=false}
}
const adding = ref(false)
const uploadError = ref('')
function openUpload(){
  pending.value = []
  uploadError.value = ''
  adding.value = true
}
function choose(file){
  pending.value.push({id:file.uid, file:file.raw, price:''})
}
async function save(){
  if (busy.value || !pending.value.length) return
  busy.value = true
  uploadError.value = ''
  try {
    while (pending.value.length) {
      const item = pending.value[0]
      const payUrl = await decode(item.file)
      await request('admin/addPayQrcode',{type:channel,payUrl,price:item.price})
      pending.value.shift()
    }
    adding.value = false
  } catch (error) {
    uploadError.value = pending.value[0].file.name + '：' + error.message
  } finally {
    busy.value = false
    await load()
  }
}
</script>
<template>
  <div class="bar" v-if="orders">
    <el-select aria-label="支付渠道" v-model="type" @change="load()"><el-option value="" label="全部渠道"/><el-option value="1" label="微信"/><el-option value="2" label="支付宝"/></el-select>
    <el-select aria-label="订单状态" v-model="state" @change="load()"><el-option value="" label="全部状态"/><el-option v-for="(label,key) in states" :key="key" :value="key" :label="label"/></el-select>
    <el-button :disabled="busy" @click="operate('delGqOrder','删除过期订单')">删除过期订单</el-button>
    <el-button :disabled="busy" @click="operate('delLastOrder','删除七天前订单')">删除七天前订单</el-button>
  </div>
  <div v-else class="bar">
    <el-button type="primary" @click="openUpload">添加固定金额收款码</el-button>
    <el-dialog v-model="adding" title="添加固定金额收款码" width="min(520px, 94vw)" destroy-on-close
      :show-close="!busy" :close-on-click-modal="!busy" :close-on-press-escape="!busy">
      <form @submit.prevent="save">
        <el-upload action="#" accept="image/*" multiple :auto-upload="false" :show-file-list="false"
          :disabled="busy" :on-change="choose">
          <el-button :disabled="busy">选择收款码图片</el-button>
        </el-upload>
        <div v-for="(item,i) in pending" :key="item.id" class="upload-row">
          <label>{{item.file.name}}
            <el-input required type="number" min=".01" step=".01" placeholder="金额（元）" v-model="item.price" :disabled="busy"/>
          </label>
          <el-button :disabled="busy" @click="pending.splice(i,1); uploadError=''">移除</el-button>
        </div>
        <el-alert v-if="uploadError" :title="uploadError" type="error" :closable="false"/>
        <div class="upload-actions">
          <el-button :disabled="busy" @click="adding=false">取消</el-button>
          <el-button native-type="submit" type="primary" :loading="busy" :disabled="!pending.length">保存二维码</el-button>
        </div>
      </form>
    </el-dialog>
  </div>
  <el-table :data="rows" row-key="id" empty-text="暂无记录">
    <template v-if="orders">
      <el-table-column label="创建时间" min-width="152"><template #default="{row}">{{date(row.createDate)}}</template></el-table-column>
      <el-table-column label="商户单号 / 云端单号" min-width="194"><template #default="{row}">{{row.payId}}<br>{{row.orderId}}</template></el-table-column>
      <el-table-column label="支付方式" width="90"><template #default="{row}">{{row.type==1?'微信':'支付宝'}}</template></el-table-column>
      <el-table-column label="实际金额 / 订单金额" min-width="145"><template #default="{row}">{{row.reallyPrice}} / {{row.price}}</template></el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{row}">
          <el-tag size="small" :type="stateTagTypes[row.state] || 'info'">{{states[row.state] || '未知状态'}}</el-tag>
        </template>
      </el-table-column>
    </template>
    <template v-else>
      <el-table-column label="二维码"><template #default="{row}"><img :src="qr(row.payUrl)" width="110" alt="固定金额收款码"></template></el-table-column>
      <el-table-column label="金额" prop="price"/>
    </template>
    <el-table-column label="操作" min-width="175"><template #default="{row}">
      <el-button v-if="orders" @click="detail=row">详情</el-button>
      <el-button v-if="orders && row.state!=1" type="primary" plain :disabled="busy" @click="operate('setBd','补单',row.id)">补单</el-button>
      <el-button type="danger" plain :disabled="busy" @click="operate(orders?'delOrder':'delPayQrcode','删除该记录',row.id)">删除</el-button>
    </template></el-table-column>
  </el-table>
  <div class="pager"><span>总共 {{count}} 条</span><el-pagination :current-page="page" :page-size="10" :total="count" layout="prev, pager, next" @current-change="load"/></div>
  <el-dialog title="订单详情" :model-value="!!detail" @close="detail=null" width="min(520px, 94vw)">
    <el-descriptions v-if="detail" :column="1" border>
      <el-descriptions-item label="商户单号">{{detail.payId}}</el-descriptions-item>
      <el-descriptions-item label="付款时间">{{date(detail.payDate)}}</el-descriptions-item>
      <el-descriptions-item label="附加参数">{{detail.param}}</el-descriptions-item>
      <el-descriptions-item label="异步回调">{{detail.notifyUrl}}</el-descriptions-item>
      <el-descriptions-item label="同步回调">{{detail.returnUrl}}</el-descriptions-item>
    </el-descriptions>
  </el-dialog>
</template>
<style scoped>
.upload-row { display: flex; align-items: flex-end; gap: 10px; margin: 14px 0 }
.upload-row label { flex: 1; min-width: 0; overflow-wrap: anywhere }
.upload-actions { display: flex; justify-content: flex-end; gap: 6px; margin-top: 20px }
</style>
