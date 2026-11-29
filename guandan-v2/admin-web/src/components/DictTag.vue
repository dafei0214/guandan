<template>
  <template v-if="item">
    <el-tag v-if="item.tag" :type="item.tag === 'primary' ? 'primary' : item.tag" size="small" disable-transitions>{{ item.label }}</el-tag>
    <span v-else>{{ item.label }}</span>
  </template>
  <span v-else>{{ value ?? '' }}</span>
</template>
<script setup>
import { computed } from 'vue'
import { useDict } from '@/utils/dict'
const props = defineProps({ type: String, value: [String, Number] })
const dict = useDict(props.type)
const item = computed(() => (dict[props.type] || []).find(d => String(d.value) === String(props.value)))
</script>
