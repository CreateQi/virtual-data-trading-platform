<script setup>
import { computed, ref } from 'vue'
const props = defineProps({categories: {type:Array, required:true}})
defineEmits(['select'])
const page = ref(0)
const pages = computed(() => Math.ceil(props.categories.length / 4))
const index = computed(() => Math.max(0, Math.min(page.value, pages.value - 1)))
const cards = computed(() => props.categories.slice(index.value * 4, index.value * 4 + 4))
</script>
<template>
  <section v-if="cards.length" class="stats" aria-label="游戏分类素材统计">
    <button v-if="pages>1" class="arrow prev" aria-label="上一组分类统计" :disabled="index===0" @click="page=index-1">‹</button>
    <div class="cards">
      <button v-for="c in cards" :key="c.id" class="stat" :style="{'--hue':(c.id*47)%360}" :aria-label="c.name+'，共 '+c.total+' 条素材'" @click="$emit('select',c.id)">
        <div class="mosaic" :class="{split:(c.covers?.length||0)>1}">
          <img v-for="(url,i) in c.covers" :key="i" :src="url" alt="" loading="lazy">
        </div>
        <strong>{{c.name}}</strong><span>+{{c.total}}</span>
      </button>
    </div>
    <button v-if="pages>1" class="arrow next" aria-label="下一组分类统计" :disabled="index>=pages-1" @click="page=index+1">›</button>
  </section>
</template>
<style scoped>
.stats {position:relative;margin:28px 0}
.cards {display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:16px}
.stat {position:relative;isolation:isolate;aspect-ratio:1.85;overflow:hidden;padding:0;border:0;background:linear-gradient(125deg,hsl(var(--hue) 33% 26%),hsl(var(--hue) 44% 43%));color:white}
.mosaic,.stat::after {position:absolute;inset:0;z-index:-1}
.mosaic {display:grid;gap:2px}.mosaic.split {background:white;grid-template-columns:minmax(0,7fr) minmax(0,3fr);grid-template-rows:repeat(2,minmax(0,1fr))}
.mosaic.split img:first-child,.mosaic.split img:last-child:nth-child(2){grid-row:span 2}
.mosaic img {min-width:0;width:100%;height:100%;min-height:0;object-fit:cover;border-radius:0}
.stat::after {content:'';background:linear-gradient(120deg,#11172545,#11172566)}
.stat strong {display:block;width:70%;font-size:clamp(16px,1.5vw,22px);text-shadow:0 1px 3px #192030}
.stat strong::after {content:'';display:block;width:30px;height:2px;background:white;margin:7px auto 0}
.stat span {position:absolute;bottom:0;right:0;width:30%;height:50%;display:grid;place-items:center;font-size:19px;font-weight:700;text-shadow:0 1px 3px #192030}
.stats .arrow {position:absolute;top:50%;transform:translateY(-50%);z-index:1;width:29px;height:29px;padding:0;border-radius:50%;background:#243549;color:white;border:2px solid white;line-height:1;font-size:20px}
.prev {left:-13px}.next {right:-13px}.arrow:disabled{opacity:.55;cursor:default}
@media(max-width:760px){.cards{grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}}
</style>
