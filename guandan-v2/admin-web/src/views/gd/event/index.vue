<template>
  <CrudPage ref="crud" :config="config">
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { post } from '@/api/request'
import { useRouter } from 'vue-router'
const router = useRouter()

const crud = ref()

async function copyEvent(r) {
  try {
    const { value } = await ElMessageBox.prompt('请输入复制后的新赛事名称（将保留赛制、规则、判罚与安全告知书，重置轮次与人数）', '一键复制比赛', {
      inputValue: `${r.name}（复制）`,
      inputValidator: v => (v && v.trim().length > 0) || '请输入新赛事名称',
      confirmButtonText: '确认复制',
      cancelButtonText: '取消',
      closeOnClickModal: false
    })
    const res = await post(`/admin/gd/event/${r.id}/copy`, { name: value.trim() })
    ElMessage.success(res.msg || '已复制生成新赛事')
    crud.value?.load?.()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') throw e
  }
}

const config = {
  title: '赛事', api: '/admin/gd/event', perm: 'gd:event', importable: true, nameField: 'name', formWidth: '860px',
  help: '发布赛程。支持一键复制历史赛事模板、分级标签（新手场/精英赛/主题赛/联谊赛/企业定制）及安全告知书。现场比赛可在“编排计分”中自动排桌、检录排重、6因子出榜、现场抽奖与四模式投屏。',
  search: [
    { prop: 'name', label: '赛事名称' }, { prop: 'eventType', label: '赛事类型', type: 'dict', dict: 'gd_event_type' },
    { prop: 'eventTag', label: '赛事标签', type: 'dict', dict: 'gd_event_tag' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_event_status' },
    { prop: 'baseId', label: '举办基地', type: 'base' }, { prop: 'startTime', label: '开赛日期', type: 'daterange' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'cover', label: '封面', type: 'image', minWidth: 70 }, { prop: 'name', label: '赛事名称', link: true, minWidth: 200 },
    { prop: 'eventTag', label: '标签', dict: 'gd_event_tag', minWidth: 92 }, { prop: 'eventType', label: '类型', dict: 'gd_event_type', minWidth: 92 }, { prop: 'baseName', label: '举办基地', sortable: false, minWidth: 150 },
    { prop: 'startTime', label: '开始时间', minWidth: 156 }, { prop: 'signupCount', label: '报名', formatter: r => `${r.signupCount}/${r.maxPlayers}`, minWidth: 76 },
    { prop: 'championPoints', label: '冠军积分', minWidth: 86 }, { prop: 'feeAmount', label: '报名费', minWidth: 80, formatter: r => (Number(r.feeAmount) > 0 ? `¥${r.feeAmount}` : '免费') },
    { prop: 'currentRound', label: '轮次', formatter: r => r.currentRound ? `${r.currentRound}/${r.totalRounds || '-'}` : '未编排', minWidth: 78 },
    { prop: 'status', label: '状态', dict: 'gd_event_status', minWidth: 80 }, { prop: 'createTime', label: '创建时间', minWidth: 156 }
  ],
  form: [
    { prop: 'name', label: '赛事名称', required: true, span: 24 },
    { prop: 'eventType', label: '赛事类型', type: 'dict', dict: 'gd_event_type', required: true },
    { prop: 'eventTag', label: '分级标签', type: 'dict', dict: 'gd_event_tag', required: true, help: '前台赛事广场支持按标签快速筛选' },
    { prop: 'baseId', label: '举办基地', type: 'base', required: true }, { prop: 'orgId', label: '所属组织', type: 'org', help: '选填：归属俱乐部或连锁门店' },
    { prop: 'startTime', label: '开始时间', type: 'datetime', required: true },
    { prop: 'endTime', label: '结束时间', type: 'datetime', required: true }, { prop: 'signupEndTime', label: '报名截止', type: 'datetime', required: true },
    { prop: 'maxPlayers', label: '人数上限', type: 'number', min: 2 }, { prop: 'championPoints', label: '冠军积分', type: 'number', help: '编排计分结束时：冠军 100%、亚军 70%、季军 50%、其余 20%' },
    { prop: 'feeAmount', label: '报名服务费(元)', type: 'number', min: 0, precision: 2, help: '0 表示免费报名；大于 0 时支持合规模拟支付与叠加券抵扣' },
    { prop: 'scoringRuleVersion', label: '计分规则版本', placeholder: '如 V2026.1', help: '锁定历史赛果口径，防止规则调整导致漂移' },
    { prop: 'playMode', label: '参赛形式', type: 'dict', dict: 'gd_play_mode', help: '个人赛每桌 4 人由系统配搭档；队伍赛每个报名为一队，每桌 2 队' },
    { prop: 'format', label: '赛制', type: 'dict', dict: 'gd_event_format', help: '支持：1积分编排赛(瑞士制) / 2随机团团转 / 3单循环(贝格尔表) / 4双循环 / 5单败淘汰赛' },
    { prop: 'totalRounds', label: '总轮数', type: 'number', min: 1, max: 20 },
    { prop: 'dealsPerRound', label: '每轮副数', type: 'number', min: 1, max: 30, help: '用于纸质记录表打印与裁判录分提示' },
    { prop: 'roundMinutes', label: '每轮限时(分)', type: 'number', min: 5, max: 180, help: '同步为大屏倒计时默认时长' },
    { prop: 'contactName', label: '联系人', maxlength: 40, placeholder: '赛事负责人/裁判长' },
    { prop: 'contactPhone', label: '联系电话', maxlength: 20, placeholder: '咨询电话' },
    { prop: 'status', label: '状态', type: 'dict', dict: 'gd_event_status' }, { prop: 'cover', label: '封面', type: 'image' },
    { prop: 'rules', label: '赛事规则', type: 'textarea', rows: 3 }, { prop: 'intro', label: '赛事介绍', type: 'textarea', rows: 3 },
    { prop: 'safetyNotice', label: '安全告知书', type: 'textarea', rows: 3, span: 24, placeholder: '参赛健康声明、禁烟禁赌文明竞赛提示等' }
  ],
  defaults: { eventType: 1, eventTag: 1, maxPlayers: 64, championPoints: 100, feeAmount: 0, scoringRuleVersion: 'V2026.1', status: 0, playMode: 1, format: 1, totalRounds: 3, dealsPerRound: 9, roundMinutes: 50 },
  actions: [
    { label: '编排计分', perm: 'gd:eventArrange:list', show: r => r.status !== 3, click: r => router.push({ path: '/event/eventArrange', query: { eventId: r.id } }) },
    { label: '复制比赛', perm: 'gd:event:add', click: copyEvent }
  ]
}
</script>
