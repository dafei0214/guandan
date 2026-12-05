<template>
  <el-select :model-value="modelValue" filterable remote clearable :multiple="multiple" :remote-method="search" :loading="loading"
             :placeholder="placeholder || (kind === 'member' ? '输入昵称/手机号搜索会员' : '输入名称搜索')" style="width:100%"
             @update:model-value="v => emit('update:modelValue', v)" @visible-change="v => v && !options.length && search('')">
    <el-option v-for="o in options" :key="o.id" :label="o.label" :value="o.id">
      <span>{{ o.label }}</span><span class="text-2" style="float:right;font-size:12px">ID {{ o.id }}</span>
    </el-option>
  </el-select>
</template>
<script setup>
import { onMounted, ref, watch } from 'vue'
import { get } from '@/api/request'
const props = defineProps({ modelValue: [Number, String, Array], kind: { type: String, default: 'member' }, multiple: Boolean, placeholder: String })
const emit = defineEmits(['update:modelValue'])
const loading = ref(false)
const options = ref([])
const conf = {
  member: { url: '/admin/gd/member/page', key: 'nickname', label: o => `${o.nickname}（${o.phone}）` },
  base: { url: '/admin/gd/base/page', key: 'name', label: o => o.name },
  event: { url: '/admin/gd/event/page', key: 'name', label: o => o.name },
  course: { url: '/admin/gd/course/page', key: 'name', label: o => o.name },
  match: { url: '/admin/gd/match/page', key: 'title', label: o => `${o.title}（${o.startTime?.slice(5, 16)}）` },
  cardType: { url: '/admin/gd/cardType/page', key: 'name', label: o => `${o.name}（¥${o.price}）` },
  couponTemplate: { url: '/admin/gd/couponTemplate/page', key: 'name', label: o => o.name },
  merchant: { url: '/admin/gd/merchant/page', key: 'name', label: o => o.name },
  org: { url: '/admin/gd/org/page', key: 'name', label: o => `${o.name}（${o.city || '-'}）` },
  instructor: { url: '/admin/gd/instructor/page', key: 'name', label: o => `${o.name} · ${o.certNo || ''}` },
  role: { url: '/admin/system/role/page', key: 'roleName', label: o => o.roleName }
}
async function search(q) {
  const c = conf[props.kind]
  loading.value = true
  try {
    const params = { pageSize: 30 }
    if (q) {
      if (props.kind === 'member' && /^\d+$/.test(q)) params.phone = q
      else params[c.key] = q
    }
    const r = await get(c.url, params, { silent: true })
    const merged = r.data.records.map(o => ({ id: o.id, label: c.label(o) }))
    const keep = options.value.filter(o => ids().includes(o.id) && !merged.some(m => m.id === o.id))
    options.value = [...keep, ...merged]
  } finally { loading.value = false }
}
const ids = () => (Array.isArray(props.modelValue) ? props.modelValue : props.modelValue ? [props.modelValue] : [])
async function ensure() {
  const missing = ids().filter(id => !options.value.some(o => o.id === id))
  if (!missing.length) return
  const c = conf[props.kind]
  for (const id of missing) {
    try { const r = await get(c.url.replace('/page', '/' + id), null, { silent: true }); options.value.push({ id: r.data.id, label: c.label(r.data) }) } catch { /* ignore */ }
  }
}
watch(() => props.modelValue, ensure)
onMounted(ensure)
</script>
