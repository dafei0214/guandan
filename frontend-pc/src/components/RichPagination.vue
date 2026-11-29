<template>
  <div class="rich-pager">
    <div class="pager-left">
      <span class="pager-stat">共 <b class="tabular-num">{{ total }}</b> 条 · 第 <b class="tabular-num">{{ pageNum }}</b> / <b class="tabular-num">{{ totalPages }}</b> 页</span>
      <el-select
        :model-value="pageSize"
        size="small"
        style="width: 96px"
        @update:model-value="onSizeChange"
      >
        <el-option :value="10" label="10 条/页" />
        <el-option :value="20" label="20 条/页" />
        <el-option :value="50" label="50 条/页" />
        <el-option :value="100" label="100 条/页" />
      </el-select>
    </div>

    <!-- 详尽分页组件：提供至少10个页面的快捷入口 + 首尾页 + 跳页 -->
    <div class="pager-right">
      <button class="pg-btn text-btn" :disabled="pageNum <= 1" @click="go(1)">首页</button>
      <button class="pg-btn" :disabled="pageNum <= 1" @click="go(pageNum - 1)">‹</button>

      <button
        v-for="p in pageSlots"
        :key="p"
        class="pg-btn tabular-num"
        :class="{ active: p === pageNum, disabled: p > totalPages }"
        :disabled="p > totalPages"
        @click="go(p)"
      >
        {{ p }}
      </button>

      <button class="pg-btn" :disabled="pageNum >= totalPages" @click="go(pageNum + 1)">›</button>
      <button class="pg-btn text-btn" :disabled="pageNum >= totalPages" @click="go(totalPages)">末页</button>

      <span class="jump-wrap">
        跳至
        <el-input-number
          v-model="jumpPage"
          :min="1"
          :max="totalPages"
          :controls="false"
          size="small"
          style="width: 52px"
          @keyup.enter="doJump"
        />
        页
        <el-button size="small" @click="doJump">跳转</el-button>
      </span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'

const props = withDefaults(defineProps<{
  total: number
  pageNum: number
  pageSize: number
}>(), {
  total: 0,
  pageNum: 1,
  pageSize: 10
})

const emit = defineEmits<{
  (e: 'update:pageNum', v: number): void
  (e: 'update:pageSize', v: number): void
  (e: 'change'): void
}>()

const totalPages = computed(() => Math.max(1, Math.ceil((props.total || 0) / (props.pageSize || 10))))
const jumpPage = ref(props.pageNum)

watch(() => props.pageNum, (v) => { jumpPage.value = v })

// 始终提供至少10个页码快捷入口窗口
const pageSlots = computed(() => {
  const tp = totalPages.value
  const windowSize = 10
  if (tp <= windowSize) {
    return Array.from({ length: windowSize }, (_, i) => i + 1)
  }
  let start = Math.max(1, props.pageNum - 4)
  let end = start + windowSize - 1
  if (end > tp) {
    end = tp
    start = Math.max(1, end - windowSize + 1)
  }
  const arr: number[] = []
  for (let i = start; i <= end; i++) arr.push(i)
  return arr
})

function go(p: number) {
  if (p < 1 || p > totalPages.value || p === props.pageNum) return
  emit('update:pageNum', p)
  emit('change')
}

function onSizeChange(s: number) {
  emit('update:pageSize', s)
  emit('update:pageNum', 1)
  emit('change')
}

function doJump() {
  const target = Math.min(totalPages.value, Math.max(1, Number(jumpPage.value) || 1))
  go(target)
}
</script>

<style scoped>
.rich-pager {
  padding-top: 8px;
  border-top: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-shrink: 0;
  font-size: 12px;
  color: var(--text-secondary);
}
.pager-left, .pager-right {
  display: flex;
  align-items: center;
  gap: 6px;
}
.pg-btn {
  min-width: 26px;
  height: 26px;
  padding: 0 6px;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background: var(--bg-surface);
  color: var(--text-primary);
  cursor: pointer;
  font-size: 12px;
  transition: all 0.15s;
}
.pg-btn:hover:not(:disabled) {
  border-color: var(--brand-primary);
  color: var(--brand-primary);
}
.pg-btn.active {
  background: var(--brand-primary);
  color: #fff;
  border-color: var(--brand-primary);
  font-weight: 600;
}
.pg-btn:disabled, .pg-btn.disabled {
  opacity: 0.36;
  cursor: not-allowed;
}
.text-btn {
  padding: 0 8px;
}
.jump-wrap {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-left: 4px;
}
</style>
