<template>
  <div class="img-upload">
    <div v-for="(u, i) in list" :key="u + i" class="img-item">
      <el-image :src="u" fit="cover" :preview-src-list="list" :initial-index="i" preview-teleported />
      <el-icon class="del" @click="remove(i)"><CircleCloseFilled /></el-icon>
    </div>
    <el-upload v-if="list.length < limit" :show-file-list="false" :http-request="upload" accept="image/*" class="uploader">
      <div class="add"><el-icon v-if="!loading"><Plus /></el-icon><el-icon v-else class="is-loading"><Loading /></el-icon></div>
    </el-upload>
  </div>
</template>
<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'
const props = defineProps({ modelValue: String, limit: { type: Number, default: 1 }, bizType: { type: String, default: 'common' } })
const emit = defineEmits(['update:modelValue'])
const loading = ref(false)
const list = computed(() => (props.modelValue ? props.modelValue.split(',').filter(Boolean) : []))
function set(arr) { emit('update:modelValue', arr.join(',')) }
function remove(i) { const a = [...list.value]; a.splice(i, 1); set(a) }
async function upload({ file }) {
  if (file.size > 10 * 1024 * 1024) return ElMessage.warning('图片不能超过10MB')
  const fd = new FormData()
  fd.append('file', file)
  fd.append('bizType', props.bizType)
  loading.value = true
  try {
    const r = await request.post('/common/upload', fd)
    set([...list.value, r.data.url])
  } finally { loading.value = false }
}
</script>
<style scoped>
.img-upload { display: flex; flex-wrap: wrap; gap: 8px; }
.img-item, .add { width: 80px; height: 80px; border-radius: 8px; position: relative; }
.img-item .el-image { width: 100%; height: 100%; border-radius: 8px; }
.del { position: absolute; top: -6px; right: -6px; color: var(--el-color-danger); background: var(--gd-card); border-radius: 50%; cursor: pointer; font-size: 18px; }
.add { border: 1px dashed var(--el-border-color); display: flex; align-items: center; justify-content: center; font-size: 22px; color: var(--gd-text-2); cursor: pointer; }
.add:hover { border-color: var(--el-color-primary); color: var(--el-color-primary); }
</style>
