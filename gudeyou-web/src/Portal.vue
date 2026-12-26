<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute,useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import QRCode from 'qrcode'
import MarkdownIt from 'markdown-it'
import { House, Star, TrendCharts, User, Phone } from '@element-plus/icons-vue'
import './storefront.css'
import CategoryStats from './CategoryStats.vue'
import MemberCenter from './MemberCenter.vue'
import VideoPayment from './VideoPayment.vue'
import AuthForm from './AuthForm.vue'
import { api,yes,money,date,copy } from './api'
const route=useRoute(),router=useRouter()
const me=ref({}),site=ref({}),categories=ref([]),catalog=ref({items:[],total:0}),detail=ref(null),delivery=ref(null)
const records=ref({items:[],page:1,total:0}),order=ref(null),qr=ref(''),busy=ref(false)
const previewIndex=ref(null)
const galleryUrls=computed(()=>(detail.value?.detail_images || []).map(id=>'/api/images/'+id))
const contactEmail=ref(''), sellerNote=ref('')
const defaultLogo = process.env.BASE_URL + 'good-you-logo.png'
const failedLogo = ref('')
const brandLogo = computed(() => {
  const url = site.value.logo?.trim()
  return url && url !== failedLogo.value ? url : defaultLogo
})
const deliveryText=computed(()=>delivery.value ? '百度网盘：'+delivery.value.link+(delivery.value.code?'\n提取码：'+delivery.value.code:'') : '')
const query=ref(''), page=computed(()=>Number(route.query.page)||1)
const markdown = new MarkdownIt({ html: false, breaks: true })
const helpHtml = computed(() => markdown.render(site.value[route.params.topic] || '内容待发布'))
const disclaimerHtml = computed(() => markdown.render(site.value.disclaimer || '内容待发布'))
const showDisclaimer = ref(false), acknowledging = ref(false)
async function acknowledgeDisclaimer() {
  if (acknowledging.value) return
  acknowledging.value = true
  try {
    await api.post('/disclaimer/acknowledge')
    showDisclaimer.value = false
  } finally {
    acknowledging.value = false
  }
}
const topics={support:'联系客服',terms:'用户协议',disclaimer:'免责声明'}
const navPaths={'素材库':'/','编辑推荐':'/?sort=featured','热门素材':'/?sort=hot','会员中心':'/member'}
const navigation=computed(()=>{
  const names=(site.value.navigation||'').split(/[,，、]/).map(name=>name.trim()).filter(name=>Object.hasOwnProperty.call(navPaths,name))
  return names.length?[...new Set(names)]:Object.keys(navPaths)
})
const navIcons={'素材库':House,'编辑推荐':Star,'热门素材':TrendCharts,'会员中心':User}
const activeNav=computed(()=>{
  if(route.path==='/')return ({featured:'编辑推荐',hot:'热门素材'})[route.query.sort]||'素材库'
  return Object.keys(navPaths).find(name=>navPaths[name]===route.path)
})
const catalogSection=ref(null)
let loadVersion=0
async function load(){
  previewIndex.value=null
  const version=++loadVersion
  delivery.value=null;detail.value=null;order.value=null;qr.value=''
  const path=route.path
  const params={q:route.query.q||'',category:route.query.category||0,sort:route.query.sort||'latest',page:page.value}
  query.value=params.q
  const [user,settings]=await Promise.all([api.get('/me'),api.get('/site')])
  if(version!==loadVersion)return
  me.value=user;site.value=settings
  showDisclaimer.value = Boolean(settings.disclaimer?.trim()) && !user.disclaimerRead
  if(path==='/'){
    const [list,cats]=await Promise.all([api.get('/materials',{params}),api.get('/categories')])
    if(version===loadVersion){catalog.value=list;categories.value=cats}
  }else if(path.startsWith('/materials/')){
    const row=await api.get(path);if(version===loadVersion)detail.value=row
  }else if(path.startsWith('/claim/')){
    if(!user.id){await goLogin(true);return}
    const id=route.params.id
    contactEmail.value='';sellerNote.value=''
    const material=await api.get('/materials/'+id+'/summary')
    if(version!==loadVersion)return
    if(yes(user.vip)||yes(material.purchased)){
      try {
        const result=await api.post('/materials/'+id+'/delivery')
        if(version===loadVersion){detail.value=material;delivery.value=result}
        return
      }catch(error){
        if(version!==loadVersion)return
        if(error.response?.status===401){await goLogin(true);return}
        if(error.response?.status!==403)throw error
      }
    }
    detail.value=material
  }else if(path==='/member'){
    const purchases=user.id?await api.get('/member/purchases',{params:{page:Math.min(2147483647,Math.max(1,parseInt(route.query.ordersPage,10)||1))}}):{items:[],page:1,total:0}
    if(version===loadVersion)records.value=purchases
  }else if(path.startsWith('/checkout/')){
    if(!user.id){await goLogin(true);return}
    const row=await api.get('/orders/'+route.params.number);if(version===loadVersion)order.value=row
  }
}
watch(()=>route.fullPath,load,{immediate:true})
async function showCategory(id){
  await router.push({path:'/',query:{category:id}})
  catalogSection.value?.scrollIntoView({behavior:'smooth'})
}
function filter(values){router.push({path:'/',query:{...route.query,page:1,...values}})}
const authPage=computed(()=>['/login','/register','/forgot-password'].includes(route.path))
function goLogin(replace=false){
  if(authPage.value)return router.push({path:'/login',query:route.query})
  const target={path:'/login',query:{redirect:route.fullPath}}
  return replace?router.replace(target):router.push(target)
}
async function buyVideo(){
  if(!me.value.id){await goLogin();return}
  if(busy.value)return
  busy.value=true
  try{
    const cents=Math.round(Number(detail.value.price)*100)
    const row=await api.post('/video-orders',{material:detail.value.id,expectedCents:cents,method:'WECHAT',email:contactEmail.value,note:sellerNote.value})
    if(row.state==='PAID'){await load();return}
    await router.push('/checkout/'+row.number)
  }finally{busy.value=false}
}
async function pay(){
  busy.value=true
  try{const result=await api.post('/orders/'+order.value.number+'/pay');qr.value=await QRCode.toDataURL(result.codeUrl)}
  finally{busy.value=false}
}
async function check(){
  order.value=await api.get('/orders/'+order.value.number)
  if(order.value.state==='PAID'){qr.value='';me.value=await api.get('/me');if(order.value.material_id||route.query.material)await router.replace('/claim/'+(order.value.material_id||route.query.material))}
  else ElMessage.info('暂未收到付款确认')
}
</script>
<template>
<el-dialog v-model="showDisclaimer" title="免责声明" width="min(720px, 92vw)" align-center
  :show-close="false" :close-on-click-modal="false" :close-on-press-escape="false">
  <article class="help-markdown disclaimer-dialog-body" tabindex="0" v-html="disclaimerHtml"></article>
  <template #footer><button class="primary" :disabled="acknowledging" @click="acknowledgeDisclaimer">{{acknowledging?'保存中…':'已知晓'}}</button></template>
</el-dialog>
<header class="top store-header"><div class="header-inner">
  <router-link class="brand" to="/"><img :src="brandLogo" alt="GOOD游戏素材库首页" @error="failedLogo=brandLogo"></router-link>
  <nav aria-label="主导航"><router-link v-for="name in navigation" :key="name" :to="navPaths[name]" :class="{active:activeNav===name}"><component :is="navIcons[name]" aria-hidden="true"/>{{name}}</router-link></nav>
    <button v-if="me.id" class="account-action" @click="api.post('/logout').then(load)"><User aria-hidden="true"/>退出登录</button>
  <div v-else class="auth-links"><User aria-hidden="true"/><router-link v-for="entry in [{path:'/login',name:'登录'},{path:'/register',name:'注册'}]" :key="entry.path" :to="{path:entry.path,query:authPage?route.query:{redirect:route.fullPath}}">{{entry.name}}</router-link></div>
</div></header>
<main class="wrap storefront"><template v-if="route.path==='/'">
<p v-if="site.notice" class="notice">{{site.notice}}</p>
<CategoryStats :categories="categories" @select="showCategory"/>
<section ref="catalogSection" class="catalog-section"><div class="catalog-heading"><div><h2>{{route.query.sort==='featured'?'编辑精选':route.query.sort==='hot'?'热门素材':'视频素材'}}</h2><small>共 {{catalog.total}} 条素材</small></div>
<form class="search" @submit.prevent="filter({q:query})"><input v-model="query" aria-label="搜索素材" placeholder="搜索游戏或素材"><button class="primary">搜索</button></form></div><div class="category-row" role="group" aria-label="游戏分类">
  <button :aria-pressed="!Number(route.query.category)" :class="{selected:!Number(route.query.category)}" @click="filter({category:0})">全部</button>
  <button v-for="c in categories" :key="c.id" :aria-pressed="Number(route.query.category)===c.id" :class="{selected:Number(route.query.category)===c.id}" @click="filter({category:c.id})">{{c.name}}</button>
</div>
<div class="sort-row"><select aria-label="排序" :value="route.query.sort||'latest'" @change="filter({sort:$event.target.value})"><option value="latest">最近更新</option><option value="hot">浏览最多</option><option value="featured">编辑推荐</option></select></div>
<div class="grid"><router-link v-for="m in catalog.items" :key="m.id" class="card" :to="'/materials/'+m.id"><div class="cover"><img v-if="m.cover" :src="m.cover" loading="lazy" alt=""><span>{{m.category}}</span><strong class="card-price">{{m.price==null?'暂未定价':'¥'+Number(m.price).toFixed(2)}}</strong></div><div class="pad"><small>{{m.game}}</small><h3>{{m.title}}</h3><p class="summary">{{m.description}}</p><small>{{date(m.updated).split(' ')[0]}} · {{m.views}} 次浏览</small></div></router-link></div><p v-if="!catalog.total">暂无符合条件的素材</p><el-pagination v-if="catalog.total>15" layout="prev,pager,next" :current-page="page" :page-size="15" :total="catalog.total" @current-change="p=>filter({page:p})"/></section></template>
<template v-else-if="route.path.startsWith('/materials/') && detail"><router-link to="/">素材库</router-link> / {{detail.category}}
<div class="columns"><article class="panel"><small>{{detail.game}} · {{detail.category}}</small><h1>{{detail.title}}</h1><video v-if="detail.preview" controls preload="metadata" :src="detail.preview"></video><p class="prose">{{detail.description}}</p><section v-if="detail.detail_images?.length" class="detail-gallery" aria-label="视频详情图片">
  <button v-if="galleryUrls.length===1" class="gallery-preview" aria-label="放大详情图" @click="previewIndex=0">
    <img :src="galleryUrls[0]" :alt="detail.title+' · 详情图'">
  </button>
  <el-carousel v-else :key="detail.id" height="100%" :interval="4000" :autoplay="previewIndex===null" :pause-on-hover="true" arrow="always">
    <el-carousel-item v-for="(url,index) in galleryUrls" :key="index+'-'+url">
      <button class="gallery-preview" :aria-label="'放大第 '+(index+1)+' 张详情图'" @click="previewIndex=index">
        <img :src="url" :alt="detail.title+' · 详情图 '+(index+1)">
      </button>
    </el-carousel-item>
  </el-carousel>
  <el-image-viewer v-if="previewIndex!==null" teleported :url-list="galleryUrls" :initial-index="previewIndex" @close="previewIndex=null"/>
</section>
<nav v-if="detail.previous || detail.next" class="material-neighbors" aria-label="相邻视频">
  <div v-if="detail.previous"><small>上一篇</small><router-link :to="'/materials/'+detail.previous">{{detail.previousTitle}}</router-link></div>
  <div v-if="detail.next" class="next"><small>下一篇</small><router-link :to="'/materials/'+detail.next">{{detail.nextTitle}}</router-link></div>
</nav></article>
<aside class="panel stack"><button class="primary" @click="router.push('/claim/'+detail.id)">获取链接</button><small>已获取 {{detail.downloads}} 次</small><small>更新于 {{date(detail.updated)}}</small><router-link class="detail-support" to="/help/support">联系客服</router-link></aside></div></template>
<section v-else-if="route.path.startsWith('/claim/') && detail" class="claim-page">
  <template v-if="delivery">
    <h1>领取信息</h1>
    <article class="panel claim-summary"><img v-if="detail.cover" :src="detail.cover" alt=""><dl>
      <dt>素材名称</dt><dd>{{detail.title}}</dd><dt>领取方式</dt><dd>{{yes(detail.purchased)?'单片购买':'会员免费领取'}}</dd>
      <dt>领取账号</dt><dd>{{me.email}}</dd><dt>领取时间</dt><dd>{{date(delivery.received_at)}}</dd>
    </dl></article>
    <article class="panel stack"><h2>发货内容</h2><textarea readonly aria-label="网盘链接和提取码" :value="deliveryText"></textarea>
      <div class="claim-actions"><button class="primary" @click="copy(deliveryText)">复制</button><button @click="QRCode.toDataURL(delivery.link).then(value=>qr=value)">生成二维码</button><a :href="delivery.link" target="_blank" rel="noopener">打开百度网盘</a></div>
      <img v-if="qr" :src="qr" width="180" alt="网盘链接二维码"></article>
  </template>
  <template v-else>
    <form class="panel video-cashier" @submit.prevent="buyVideo"><dl>
      <dt>订单名称</dt><dd>{{detail.title}}（标配 × 1）</dd>
      <dt>订单金额</dt><dd class="claim-price">{{detail.price==null?'暂未定价':Number(detail.price).toFixed(2)+'元'}}</dd>
      <dt>支付方式</dt><dd class="claim-actions"><label><input type="radio" value="WECHAT" checked> 微信支付</label></dd>
      <dt><label for="purchase-email">电子邮箱</label></dt><dd><input id="purchase-email" type="email" maxlength="190" v-model.trim="contactEmail" placeholder="电子邮箱（选填）"></dd>
      <dt><label for="purchase-note">给卖家留言</label></dt><dd><textarea id="purchase-note" maxlength="500" v-model.trim="sellerNote" placeholder="给卖家留言（选填）"></textarea></dd>
      <dt>购买须知</dt><dd class="purchase-notice">本商品为数字商品，完成交付后不支持无理由退款，依法应予退款的情形除外。</dd>
      <dt></dt><dd><button class="primary" :disabled="busy||detail.price==null" :aria-busy="busy"><span v-if="busy" class="payment-spinner" aria-hidden="true"></span>{{busy?'正在结算中…':me.id?'立即支付':'登录后支付'}}</button></dd>
    </dl></form>
  </template>
</section>
<AuthForm v-else-if="authPage" :key="route.path"/>
<MemberCenter v-else-if="route.path==='/member'" :me="me" :records="records" @login="goLogin()" @refresh="load" @page="p=>router.push({path:'/member',query:{...route.query,ordersPage:p}})"/>
<VideoPayment v-else-if="route.path.startsWith('/checkout/') && order?.material_id" :key="order.number" :order="order"/>
<section v-else-if="route.path.startsWith('/checkout/') && order" class="panel narrow"><h1>{{order?.material_id?'视频收银台':'会员收银台'}}</h1><div v-if="order" class="stack"><h2>{{order.title||order.plan_name}} · {{order.material_id?'标配 × 1':order.days+' 天'}}</h2><small>订单号 {{order.number}}</small><h2>¥ {{money(order.cents)}}</h2><template v-if="order.state==='PENDING'"><button class="primary" :disabled="busy" @click="pay">微信扫码支付</button><img v-if="qr" :src="qr" width="200" alt="微信支付二维码"><button @click="check">查询支付结果</button></template><template v-else><p>{{order.material_id?'视频购买成功。':'付款成功，会员已开通。'}}</p><router-link :to="(order.material_id||route.query.material)?'/claim/'+(order.material_id||route.query.material):'/member'">{{order.material_id||route.query.material?'查看发货内容':'返回会员中心'}}</router-link></template></div></section>
<section v-else-if="route.path.startsWith('/help/')" class="panel"><h1>{{topics[route.params.topic]}}</h1><article class="help-markdown" v-html="helpHtml"></article></section>
<footer v-if="!authPage">
  <router-link to="/help/support">{{topics.support}}</router-link>
  <router-link to="/help/terms">{{topics.terms}}</router-link>
  <router-link to="/help/disclaimer">{{topics.disclaimer}}</router-link>
</footer></main>
<router-link v-if="route.path !== '/help/support'" class="floating-support" to="/help/support" aria-label="联系客服">
  <Phone aria-hidden="true"/><span aria-hidden="true">联系客服</span>
</router-link>
</template>
