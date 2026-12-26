<script setup>
import ChangePassword from './ChangePassword.vue'
import { computed,onMounted,ref,watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api,date,money,yes } from './api'
import VisitStats from './VisitStats.vue'
import AdminSignIn from './AdminSignIn.vue'
import MaterialImages from './MaterialImages.vue'
const defaultLogo = process.env.BASE_URL + 'good-you-logo.png'
const configuredLogo = ref(''), failedLogo = ref('')
const logo = computed(() => configuredLogo.value && configuredLogo.value !== failedLogo.value ? configuredLogo.value : defaultLogo)
onMounted(async () => {
  const settings = await api.get('/site')
  configuredLogo.value = settings.logo?.trim() || ''
})
const uploading=ref(false)
const storefrontUrl=process.env.VUE_APP_STOREFRONT_URL || 'http://localhost:5500/'
const sections={materials:'视频素材',categories:'游戏分类',users:'用户与会员',plans:'会员套餐',orders:'支付订单',site:'站点设置'}
const fields={
 materials:[['title','素材标题'],['game','所属游戏'],['category_id','分类','category'],['description','素材介绍','area'],['price','视频售价（元）','price'],['preview','样片 HTTPS 地址'],['link','百度网盘分享链接'],['code','提取码'],['published','已上架','flag'],['featured','编辑推荐','flag']],
 categories:[['name','分类名称'],['sortOrder','排序值（越大越靠前）','sort']],plans:[['name','套餐名称'],['days','有效天数','number'],['cents','价格（分）','number'],['enabled','在售','flag']],
 site:[['logo','Logo HTTPS 地址'],['navigation','导航顺序（素材库、编辑推荐、热门素材、会员中心，用逗号分隔）'],['notice','公告'],['invalidEmails','无效邮箱（邮箱地址或 @域名，多个用英文逗号分隔）'],['support','客服联系信息','area'],['terms','用户协议','area'],['disclaimer','免责声明','area']]
}
const active=ref(false),tab=ref('materials'),rows=ref([]),cats=ref([]),draft=ref({}),dialog=ref(false),query=ref(''),busy=ref(false)
const extendsFor=ref(null),days=ref(30)
const history=ref([]),historyOpen=ref(false)
async function deleteUser(user) {
 if (busy.value) return
 try {
   await ElMessageBox.confirm('删除 ' + user.email + ' 后，该账号将无法登录，历史订单会保留。', '确认删除用户', {
     confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
   })
 } catch { return }
 busy.value=true
 try {
   await api.delete('/admin/users/'+user.id)
   if(tab.value==='users'){
     rows.value=rows.value.filter(row=>row.id!==user.id)
     currentPage.value=Math.min(currentPage.value,Math.max(1,Math.ceil(visible.value.length/pageSize)))
   }
   ElMessage.success('用户已删除')
 } catch(error) {
   if(!error.isAxiosError) throw error
 } finally { busy.value=false }
}
async function memberHistory(id){
 history.value=await api.get('/admin/users/'+id+'/history')
 historyOpen.value=true
}
const editorOnly=ref(false)
const menu=computed(()=>editorOnly.value?{materials:sections.materials,categories:sections.categories}:sections)
const visible=computed(()=>rows.value.filter(row=>[row.title,row.name,row.game,row.email,row.number,row.plan_name].some(v=>String(v||'').toLowerCase().includes(query.value.trim().toLowerCase()))))
const pageSize = 10
const currentPage = ref(1)
const pageRows = computed(() => {
  const start = (currentPage.value - 1) * pageSize
  return visible.value.slice(start, start + pageSize)
})
watch(query, () => { currentPage.value = 1 })
async function open(key){
 currentPage.value=1
 tab.value=key;query.value='';rows.value=[]
 const endpoint=key==='categories'?'/'+key:'/admin/'+key
 const data=await api.get(endpoint)
 if(tab.value!==key)return
 if(key==='site'){configuredLogo.value=data.logo?.trim() || '';draft.value={...data,navigation:(data.navigation||'').split(/[,，、]/).map(name=>name.trim()).filter(name=>['素材库','编辑推荐','热门素材','会员中心'].includes(name)).join('，')};return}
 rows.value=data
 if(key==='materials')cats.value=await api.get('/categories')
}
async function restore(){
 const session=await api.get('/session')
 active.value=session.admin;editorOnly.value=session.editorOnly
 if(active.value){
   if(window.location.hash==='#/login') window.history.replaceState(null,'',window.location.pathname+window.location.search)
   await open('materials')
 }
}
onMounted(() => { if(window.location.hash!=='#/login') return restore() })
async function reconcile(number){
 const result=await api.post('/admin/orders/'+number+'/reconcile')
 await open('orders')
 ElMessage.info(result.state==='SUCCESS'?'支付已确认，会员已生效':'微信支付状态：'+result.state)
}
function edit(row={}){
 draft.value={}
 if(tab.value==='materials'){
   draft.value.cover_id=row.cover_id || ''
   draft.value.cover=row.cover_id ? '' : row.cover || ''
   draft.value.detail_images=[...(row.detail_images || [])]
 }
 if(row.id)draft.value.id=row.id
 for(const [key,,type] of fields[tab.value])draft.value[key]=type==='flag'?yes(row[key]):row[key]??(type==='sort'?0:'')
 dialog.value=true
}
async function save(){
 if(uploading.value || busy.value)return
 busy.value=true
 try{await api.post('/admin/'+tab.value,draft.value);dialog.value=false;await open(tab.value);ElMessage.success('已保存')}
 finally{busy.value=false}
}
async function extend(){
 busy.value=true
 try{await api.post('/admin/users/'+extendsFor.value.id+'/extend',{days:days.value});extendsFor.value=null;await open('users');ElMessage.success('会员有效期已延长')}
 finally{busy.value=false}
}
</script>
<template><AdminSignIn v-if="!active" :storefront-url="storefrontUrl" :logo="logo" @logo-error="failedLogo=logo" @authenticated="restore"/>
<div v-else class="workspace"><aside class="sidebar"><img class="brand-image" :src="logo" alt="GOOD游戏素材库" @error="failedLogo=logo"><small>游戏视频管理后台</small><button v-for="(name,key) in menu" :key="key" :class="{current:tab===key}" @click="open(key)">{{name}}</button><ChangePassword @changed="active=false"/><button @click="api.post('/logout').then(()=>active=false)">退出登录</button></aside>
<main class="admin"><header class="between"><small>管理后台 / {{sections[tab]}}</small><a href="https://gudeyou.icu">访问用户端 ↗</a></header><VisitStats v-if="!editorOnly && tab==='materials'"/><div class="between"><h1>{{sections[tab]}}</h1><button v-if="['materials','categories','plans'].includes(tab)" class="primary" @click="edit()">＋ 新增{{sections[tab]}}</button></div>
<form v-if="tab==='site'" class="panel stack" @submit.prevent="save"><label v-for="[key,name,type] in fields.site" :key="key">{{name}}<textarea v-if="type==='area'" v-model="draft[key]"></textarea><input v-else v-model="draft[key]"></label><button class="primary" :disabled="busy">保存设置</button></form>
<div v-else class="panel list-panel"><input v-model="query" placeholder="搜索当前列表" aria-label="搜索当前列表"><table><thead><tr><th v-for="name in ({materials:['标题','游戏 / 分类','售价','状态','操作'],categories:['分类','排序值','上架素材','操作'],users:['邮箱','注册时间','最近登录时间','会员到期时间','操作'],plans:['套餐','有效期','价格','状态','操作'],orders:['订单号 / 用户','套餐','金额','状态','创建时间','交易号','收件邮箱 / 留言']})[tab]">{{name}}</th></tr></thead><tbody>
<tr v-for="r in pageRows" :key="r.id||r.number"><template v-if="tab==='materials'"><td>{{r.title}}</td><td>{{r.game}} / {{r.category}}</td><td>{{r.price==null?'未定价':'¥'+Number(r.price).toFixed(2)}}</td><td>{{yes(r.published)?'已上架':'草稿'}}</td></template><template v-if="tab==='categories'"><td>{{r.name}}</td><td>{{r.sortOrder}}</td><td>{{r.total}}</td></template><template v-if="tab==='plans'"><td>{{r.name}}</td><td>{{r.days}} 天</td><td>¥{{money(r.cents)}}</td><td>{{yes(r.enabled)?'在售':'已停用'}}</td></template>
<template v-if="tab==='users'"><td>{{r.email}}</td><td>{{date(r.registered_at)}}</td><td>{{date(r.last_login_at)}}</td><td>{{date(r.expires_at)}}</td><td><button @click="memberHistory(r.id)">开通记录</button> <button @click="extendsFor=r;days=30">延长有效期</button> <button :disabled="busy" @click="deleteUser(r)">删除</button></td></template><template v-if="tab==='orders'"><td>{{r.number}}<br>{{r.email}}</td><td>{{r.title||r.plan_name}}</td><td>¥{{money(r.cents)}}</td><td>{{r.state==='PAID'?'已支付':'待支付'}}</td><td>{{date(r.created)}}</td><td>{{r.transaction_id||'—'}} <button v-if="r.state==='PENDING'" @click="reconcile(r.number)">向微信查单</button></td><td>{{r.contact_email||'—'}}<br>{{r.note||'—'}}</td></template>
<td v-if="fields[tab]"><button @click="edit(r)">编辑</button></td></tr></tbody></table><p v-if="!visible.length">暂无记录</p>
<div v-else class="list-pagination"><span>总共 {{visible.length}} 条</span>
  <el-pagination size="small" v-model:current-page="currentPage" :page-size="pageSize" :total="visible.length" layout="prev, pager, next"/>
</div></div></main></div>
<el-dialog v-model="dialog" :show-close="!uploading" :close-on-click-modal="!uploading" :close-on-press-escape="!uploading" :title="(draft.id?'编辑':'新增')+sections[tab]" width="530px"><form class="stack" @submit.prevent="save"><label v-for="[key,name,type] in fields[tab]" :key="key"><span>{{name}}</span><textarea v-if="type==='area'" v-model="draft[key]"></textarea><select v-else-if="type==='category'" required v-model="draft[key]"><option disabled value="">请选择分类</option><option v-for="c in cats" :value="c.id">{{c.name}}</option></select><input v-else-if="type==='flag'" type="checkbox" v-model="draft[key]"><input v-else-if="type==='price'" type="number" min="0" max="9999999.99" step="0.01" placeholder="未定价" v-model="draft[key]"><input v-else-if="type==='sort'" required type="number" min="-2147483648" max="2147483647" step="1" v-model="draft[key]"><input v-else-if="type==='number'" required type="number" step="1" min="1" v-model="draft[key]"><input v-else v-model="draft[key]" :required="['title','game','link','name'].includes(key)"></label><MaterialImages v-if="tab==='materials'" v-model:cover-id="draft.cover_id" v-model:legacy-cover="draft.cover" v-model:details="draft.detail_images" @uploading="uploading=$event"/><button class="primary" :disabled="busy || uploading">保存</button></form></el-dialog>
<el-dialog v-model="historyOpen" title="会员开通记录"><p v-if="!history.length">暂无开通记录</p><p v-for="event in history">{{date(event.created)}} · {{event.source===  'PAYMENT' ? '订单开通' : '人工开通'}} · {{event.days}} 天 · 有效至 {{date(event.expires_at)}}</p></el-dialog><el-dialog :model-value="!!extendsFor" @close="extendsFor=null" title="延长会员有效期" width="380px"><form class="stack" @submit.prevent="extend"><p>{{extendsFor?.email}}</p><label>增加天数<input type="number" min="1" max="3650" required v-model="days"></label><button class="primary" :disabled="busy">确认延长</button></form></el-dialog></template>
