<template>
  <ProCrudPage
    title="会员基地次卡"
    api-url="/biz/member-quotas"
    export-url="/biz/member-quotas/export"
    export-name="会员按基地剩余免费次卡明细"
    search-placeholder="会员昵称 / 合作基地名称"
    help-text="按【会员 × 合作基地】维度精确展示 211元季卡与 985元畅打年卡在各个合作基地的剩余免费核销次数，管理员可直接微调配额。"
    :can-add="false"
    :can-delete="false"
    :perms="{ edit: 'member:card:edit', export: 'member:card:export' }"
    :filters="[{
      prop: 'cardType', label: '卡种', type: 'select',
      options: [{ label: '985畅打年卡', value: 'CARD_985' }, { label: '211竞技季卡', value: 'CARD_211' }]
    }]"
    :columns="columns"
    :form-fields="formFields"
  />
</template>

<script setup lang="ts">
import ProCrudPage, { ColumnDef, FormFieldDef } from '@/components/ProCrudPage.vue'

const columns: ColumnDef[] = [
  { prop: 'userNickname', label: '会员昵称', minWidth: 120, clickable: true },
  { prop: 'baseName', label: '所属合作基地', minWidth: 180, clickable: true },
  {
    prop: 'cardType', label: '会员卡种', width: 112, align: 'center',
    tagMap: { CARD_985: { label: '985畅打年卡', type: 'warning' }, CARD_211: { label: '211竞技季卡', type: 'primary' } }
  },
  { prop: 'totalTimes', label: '总配额', width: 84, sortable: true, align: 'center' },
  { prop: 'usedTimes', label: '已核销', width: 84, sortable: true, align: 'center' },
  { prop: 'remainingTimes', label: '剩余免费次数', width: 115, sortable: true, align: 'center', formatter: (r) => `${r.remainingTimes} 次` },
  { prop: 'expireTime', label: '有效期至', width: 148 },
  { prop: 'createTime', label: '提交时间', width: 148, sortable: true }
]

const formFields: FormFieldDef[] = [
  { prop: 'userNickname', label: '会员昵称', disableOnEdit: true },
  { prop: 'baseName', label: '合作基地', disableOnEdit: true },
  { prop: 'totalTimes', label: '总配额次数', type: 'number', min: 0, max: 999 },
  { prop: 'usedTimes', label: '已核销次数', type: 'number', min: 0, max: 999 },
  { prop: 'remainingTimes', label: '剩余免费次数', type: 'number', min: 0, max: 999, required: true },
  { prop: 'expireTime', label: '有效期至', type: 'datetime' }
]
</script>
