<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from './api'

const props = defineProps({
  coverId: String,
  legacyCover: String,
  details: { type: Array, required: true }
})
const emit = defineEmits(['update:coverId', 'update:legacyCover', 'update:details', 'uploading'])
const uploading = ref(false)
const imageUrl = id => '/api/images/' + id

function clearCover() {
  emit('update:coverId', '')
  emit('update:legacyCover', '')
}
async function upload(event, isCover) {
  const files = Array.from(event.target.files)
  event.target.value = ''
  if (!files.length || uploading.value) return
  if (!isCover && props.details.length + files.length > 100) return ElMessage.error('详情图片最多 100 张')
  if (files.some(file => file.size > 8 * 1024 * 1024)) return ElMessage.error('每张图片最多 8 MB')
  uploading.value = true
  emit('uploading', true)
  const next = [...props.details]
  try {
    for (const file of files) {
      const form = new FormData()
      form.append('file', file)
      const { id } = await api.post('/admin/images', form)
      if (isCover) {
        emit('update:coverId', id)
        emit('update:legacyCover', '')
      } else {
        next.push(id)
        emit('update:details', [...next])
      }
    }
  } finally {
    uploading.value = false
    emit('uploading', false)
  }
}
</script>
<template>
  <fieldset :disabled="uploading" class="media-fields">
    <label>封面图片<input type="file" accept="image/png,image/jpeg" @change="upload($event,true)"></label>
    <div v-if="coverId || legacyCover" class="preview">
      <img :src="coverId ? imageUrl(coverId) : legacyCover" alt="素材封面">
      <button type="button" @click="clearCover">移除封面</button>
    </div>
    <label>详情图片<input type="file" accept="image/png,image/jpeg" multiple @change="upload($event,false)"></label>
    <small>{{ uploading ? '正在上传…' : '支持 JPG、PNG，每张最多 8 MB。详情图片按添加顺序展示。' }}</small>
    <div v-for="(id,index) in details" :key="id+'-'+index" class="preview">
      <img :src="imageUrl(id)" :alt="'详情图 '+(index+1)">
      <button type="button" @click="emit('update:details',details.filter((_,i)=>i!==index))">移除第 {{ index+1 }} 张</button>
    </div>
  </fieldset>
</template>
<style scoped>
.media-fields { display:grid;gap:12px;border:1px solid #dce4e6;border-radius:10px;padding:14px;min-width:0 }
.preview {display:flex;align-items:center;gap:12px}.preview img {width:96px;height:64px;object-fit:cover}
</style>
