<template>
  <CrudPage ref="crud" :config="config">
    <template #summary>
      <div class="rules">
        <span>说明：约局开局后 {{ rules.reviewDays ?? 7 }} 天内，同局成员可互评守时、牌品、牌技（1-5 星）并选择标签，评价匿名展示在被评价人主页；违规评价可“隐藏”，隐藏后不再计入评分。</span>
      </div>
    </template>
  </CrudPage>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { get, put } from '@/api/request'

const crud = ref()
const rules = ref({})
onMounted(async () => { try { rules.value = (await get('/app/social/rules')).data } catch { /* ignore */ } })

async function setStatus(r, c, status) {
  await ElMessageBox.confirm(status === 1 ? `隐藏【${r.reviewerName}】对【${r.targetName}】的评价？隐藏后不再展示、不计入评分。` : '恢复显示该评价？', '提示', { type: 'warning', closeOnClickModal: false })
  await put('/admin/gd/matchReview', { id: r.id, status })
  ElMessage.success(status === 1 ? '已隐藏' : '已恢复显示'); c.load()
}

const stars = v => '★'.repeat(v || 0) + '☆'.repeat(5 - (v || 0))
const config = {
  title: '局后互评', api: '/admin/gd/matchReview', perm: 'gd:matchReview', noAdd: true, noEdit: true,
  search: [
    { prop: 'matchId', label: '约局', type: 'match' }, { prop: 'targetId', label: '被评价人', type: 'member' }, { prop: 'reviewerId', label: '评价人', type: 'member' },
    { prop: 'tags', label: '标签' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_review_status' }, { prop: 'createTime', label: '评价时间', type: 'daterange' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'matchTitle', label: '约局', sortable: false, minWidth: 150 },
    { prop: 'reviewerName', label: '评价人', sortable: false }, { prop: 'targetName', label: '被评价人', sortable: false },
    { prop: 'punctual', label: '守时', minWidth: 70 }, { prop: 'manner', label: '牌品', minWidth: 70 }, { prop: 'skill', label: '牌技', minWidth: 70 },
    { prop: 'tags', label: '标签', minWidth: 150 }, { prop: 'content', label: '评价内容', minWidth: 200 },
    { prop: 'status', label: '状态', dict: 'gd_review_status', minWidth: 80 }, { prop: 'createTime', label: '评价时间', minWidth: 160 }
  ],
  detail: [
    { prop: 'id', label: 'ID' }, { prop: 'matchTitle', label: '约局' }, { prop: 'reviewerName', label: '评价人' }, { prop: 'targetName', label: '被评价人' },
    { prop: 'punctual', label: '守时', formatter: r => stars(r.punctual) }, { prop: 'manner', label: '牌品', formatter: r => stars(r.manner) },
    { prop: 'skill', label: '牌技', formatter: r => stars(r.skill) }, { prop: 'tags', label: '标签' }, { prop: 'content', label: '评价内容', long: true },
    { prop: 'status', label: '状态', dict: 'gd_review_status' }, { prop: 'createTime', label: '评价时间' }
  ],
  actions: [
    { label: '隐藏', perm: 'gd:matchReview:edit', type: 'warning', show: r => r.status === 0, click: (r, c) => setStatus(r, c, 1) },
    { label: '恢复显示', perm: 'gd:matchReview:edit', type: 'success', show: r => r.status === 1, click: (r, c) => setStatus(r, c, 0) }
  ]
}
</script>

<style scoped>
.rules { font-size: 12px; color: var(--gd-text-2); background: var(--el-fill-color-light); border-radius: 8px; padding: 6px 12px; margin-bottom: 10px; }
</style>
