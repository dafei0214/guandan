<template>
  <el-popover placement="top" :width="width" trigger="click">
    <template #reference>
      <el-icon class="help-icon" @click.stop><QuestionFilled /></el-icon>
    </template>
    <div style="font-size:13px;line-height:1.7;white-space:pre-line">{{ content }}</div>
  </el-popover>
</template>
<script setup>
defineProps({ content: String, width: { type: Number, default: 280 } })
</script>
