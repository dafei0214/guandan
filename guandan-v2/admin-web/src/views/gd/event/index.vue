<template>
  <CrudPage ref="crud" :config="config">
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { useRouter } from 'vue-router'
const router = useRouter()

const crud = ref()

const config = {
  title: '赛事', api: '/admin/gd/event', perm: 'gd:event', importable: true, nameField: 'name',
  help: '发布赛程。状态由定时任务自动流转：到开始时间变为“进行中”，到结束时间变为“已结束”。现场比赛可在“编排计分”中自动排桌、选手扫码录分、实时出榜，结束后自动写入名次与积分；也可在“成绩积分录入”中手工录入。',
  search: [
    { prop: 'name', label: '赛事名称' }, { prop: 'eventType', label: '赛事类型', type: 'dict', dict: 'gd_event_type' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_event_status' },
    { prop: 'baseId', label: '举办基地', type: 'base' }, { prop: 'startTime', label: '开赛日期', type: 'daterange' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'cover', label: '封面', type: 'image', minWidth: 70 }, { prop: 'name', label: '赛事名称', link: true, minWidth: 200 },
    { prop: 'eventType', label: '类型', dict: 'gd_event_type', minWidth: 100 }, { prop: 'baseName', label: '举办基地', sortable: false, minWidth: 160 },
    { prop: 'startTime', label: '开始时间', minWidth: 160 }, { prop: 'signupCount', label: '报名', formatter: r => `${r.signupCount}/${r.maxPlayers}`, minWidth: 80 },
    { prop: 'championPoints', label: '冠军积分', minWidth: 90 }, { prop: 'feeAmount', label: '报名费', minWidth: 82, formatter: r => (Number(r.feeAmount) > 0 ? `¥${r.feeAmount}` : '免费') }, { prop: 'currentRound', label: '轮次', formatter: r => r.currentRound ? `${r.currentRound}/${r.totalRounds || '-'}` : '未编排', minWidth: 80 }, { prop: 'status', label: '状态', dict: 'gd_event_status', minWidth: 80 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'name', label: '赛事名称', required: true, span: 24 }, { prop: 'eventType', label: '赛事类型', type: 'dict', dict: 'gd_event_type', required: true },
    { prop: 'baseId', label: '举办基地', type: 'base', required: true }, { prop: 'orgId', label: '所属组织', type: 'org', help: '选填：归属俱乐部或连锁门店' },
    { prop: 'startTime', label: '开始时间', type: 'datetime', required: true },
    { prop: 'endTime', label: '结束时间', type: 'datetime', required: true }, { prop: 'signupEndTime', label: '报名截止', type: 'datetime', required: true },
    { prop: 'maxPlayers', label: '人数上限', type: 'number', min: 2 }, { prop: 'championPoints', label: '冠军积分', type: 'number', help: '编排计分结束时：冠军 100%、亚军 70%、季军 50%、其余 20%' },
    { prop: 'feeAmount', label: '报名服务费(元)', type: 'number', min: 0, precision: 2, help: '0 表示免费报名；大于 0 时支持合规模拟支付与叠加券抵扣' },
    { prop: 'scoringRuleVersion', label: '计分规则版本', placeholder: '如 V2026.1', help: '锁定历史赛果口径，防止规则调整导致漂移' },
    { prop: 'playMode', label: '参赛形式', type: 'dict', dict: 'gd_play_mode', help: '个人赛每桌 4 人由系统配搭档；队伍赛每个报名为一队，每桌 2 队' },
    { prop: 'format', label: '赛制', type: 'dict', dict: 'gd_event_format', help: '支持：1积分编排赛(瑞士制) / 2随机团团转 / 3单循环(贝格尔表) / 4双循环 / 5单败淘汰赛' },
    { prop: 'totalRounds', label: '总轮数', type: 'number', min: 1, max: 20 },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_event_status' }, { prop: 'cover', label: '封面', type: 'image' },
    { prop: 'rules', label: '赛事规则', type: 'textarea' }, { prop: 'intro', label: '赛事介绍', type: 'textarea' }
  ],
  defaults: { eventType: 1, maxPlayers: 64, championPoints: 100, feeAmount: 0, scoringRuleVersion: 'V2026.1', status: 0, playMode: 1, format: 1, totalRounds: 3 },
  actions: [
    { label: '编排计分', perm: 'gd:eventArrange:list', show: r => r.status !== 3, click: r => router.push({ path: '/event/eventArrange', query: { eventId: r.id } }) }
  ]
}
</script>
