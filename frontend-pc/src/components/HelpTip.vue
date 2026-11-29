<template>
  <el-popover trigger="click" :width="width" placement="bottom-start" popper-class="help-tip-popper">
    <template #reference>
      <span class="help-tip-icon" :title="title || '点击查看操作提示'">?</span>
    </template>
    <div class="help-tip-content">
      <div v-if="title" class="help-tip-title">{{ title }}</div>
      <div class="help-tip-body">{{ content }}</div>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
defineProps<{
  title?: string
  content: string
  width?: number
}>()
</script>

<style scoped>
.help-tip-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 17px;
  height: 17px;
  border-radius: 50%;
  font-size: 11px;
  font-weight: 700;
  color: var(--text-muted);
  border: 1px solid var(--border-color);
  background: var(--bg-elevated);
  cursor: pointer;
  user-select: none;
  transition: all 0.15s;
  flex-shrink: 0;
}
.help-tip-icon:hover {
  color: var(--brand-primary);
  border-color: var(--brand-primary);
  background: var(--brand-soft);
}
.help-tip-title {
  font-weight: 600;
  font-size: 13px;
  margin-bottom: 4px;
  color: var(--text-primary);
}
.help-tip-body {
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-secondary);
}
</style>
