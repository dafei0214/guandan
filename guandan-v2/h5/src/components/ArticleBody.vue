<template>
  <div class="ab">
    <template v-for="(b, i) in blocks" :key="i">
      <h3 v-if="b.t === 'h'">{{ b.v }}</h3>
      <ul v-else-if="b.t === 'ul'"><li v-for="(x, j) in b.v" :key="j">{{ x }}</li></ul>
      <p v-else>{{ b.v }}</p>
    </template>
  </div>
</template>
<script setup>
import { computed } from 'vue'
/** 轻量正文渲染：## 小标题、- 列表、空行分段（纯文本渲染，不解析 HTML） */
const props = defineProps({ text: { type: String, default: '' } })
const blocks = computed(() => {
  const out = []
  for (const raw of props.text.split('\n')) {
    const l = raw.trim()
    if (!l) continue
    if (l.startsWith('## ')) out.push({ t: 'h', v: l.slice(3) })
    else if (l.startsWith('- ')) {
      const last = out[out.length - 1]
      if (last && last.t === 'ul') last.v.push(l.slice(2)); else out.push({ t: 'ul', v: [l.slice(2)] })
    } else out.push({ t: 'p', v: l })
  }
  return out
})
</script>
<style scoped>
.ab { font-size: 16px; line-height: 1.75; }
.ab h3 { font-size: 18px; margin: 20px 0 6px; } .ab h3:first-child { margin-top: 0; }
.ab p { margin: 8px 0; } .ab ul { margin: 6px 0; padding-left: 20px; } .ab li { margin: 4px 0; }
</style>
