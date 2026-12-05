<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { useDict } from '@/utils/dict'

const crud = ref()
const dicts = useDict('gd_coach_level')
const audit = (pass) => async (r, c) => {
  let remark = '审核通过', level = r.applyLevel
  if (pass) {
    const opts = (dicts.gd_coach_level || []).map(o => `${o.value}=${o.label}`).join('，')
    const v = (await ElMessageBox.prompt(`确认通过【${r.name}】，并确定陪打等级（${opts}）。默认按申请等级。`, '审核通过', { inputValue: String(r.applyLevel || 1), inputPattern: /^[1-4]$/, inputErrorMessage: '请输入 1-4', closeOnClickModal: false })).value
    level = Number(v)
  } else remark = (await ElMessageBox.prompt('请填写驳回原因（将通知申请人）', '驳回', { inputPattern: /\S+/, inputErrorMessage: '请填写原因', closeOnClickModal: false })).value
  const res = await c.put('/admin/gd/coach/audit/' + r.id, { pass, level, remark }); ElMessage.success(res.msg); c.load()
}
const config = {
  title: '陪打师', api: '/admin/gd/coach', perm: 'gd:coach', nameField: 'name',
  help: '会员在 H5“我的 → 陪打工作台”申请入驻并选择申请等级，审核通过时由平台确定等级，按“陪打收费标准”收费。已入驻的陪打师申请调整等级时也会出现在“待审核”里，审核前仍按原等级接单。\n“推荐”的陪打师在 H5 列表靠前展示。',
  search: [{ prop: 'name', label: '展示名' }, { prop: 'memberId', label: '会员', type: 'member' }, { prop: 'level', label: '等级', type: 'dict', dict: 'gd_coach_level' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_coach_status' }, { prop: 'city', label: '城市' }],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'avatar', label: '头像', type: 'image', minWidth: 70 }, { prop: 'name', label: '展示名', link: true, minWidth: 150 },
    { prop: 'memberName', label: '会员', sortable: false, minWidth: 110 }, { prop: 'level', label: '等级', dict: 'gd_coach_level', minWidth: 80 }, { prop: 'applyLevel', label: '申请等级', dict: 'gd_coach_level', minWidth: 90 },
    { prop: 'areas', label: '陪打区域', minWidth: 150 }, { prop: 'rating', label: '评分', minWidth: 70 }, { prop: 'orderCount', label: '完成单', minWidth: 80 },
    { prop: 'status', label: '状态', dict: 'gd_coach_status', minWidth: 90 }, { prop: 'createTime', label: '申请时间', minWidth: 160 }
  ],
  form: [
    { prop: 'memberId', label: '对应会员', type: 'member', required: true, help: '该会员在 H5 中进入陪打工作台接单' }, { prop: 'name', label: '展示名', required: true, maxlength: 30 },
    { prop: 'level', label: '陪打等级', type: 'dict', dict: 'gd_coach_level', required: true }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_coach_status' },
    { prop: 'gender', label: '性别', type: 'radio', dict: 'sys_user_gender' }, { prop: 'playYears', label: '掼蛋年限', type: 'number', min: 0, max: 80 },
    { prop: 'city', label: '城市' }, { prop: 'areas', label: '陪打区域', required: true, placeholder: '多个用逗号分隔，如 新街口,鼓楼,线上复盘' },
    { prop: 'weekdays', label: '可约星期', required: true, placeholder: '1-7，逗号分隔，如 1,2,3,4,5,6,7' }, { prop: 'timeStart', label: '每日可约开始', required: true, placeholder: 'HH:mm，如 10:00' },
    { prop: 'timeEnd', label: '每日可约结束', required: true, placeholder: 'HH:mm，如 22:00' }, { prop: 'skills', label: '擅长标签', placeholder: '逗号分隔，如 记牌,复盘' },
    { prop: 'abilitySkill', label: '牌技(0-100)', type: 'number', min: 0, max: 100 }, { prop: 'abilityCoop', label: '配合(0-100)', type: 'number', min: 0, max: 100 },
    { prop: 'abilityTeach', label: '讲解(0-100)', type: 'number', min: 0, max: 100 }, { prop: 'abilityMind', label: '心态(0-100)', type: 'number', min: 0, max: 100 },
    { prop: 'recommend', label: '推荐', type: 'radio', options: [{ label: '否', value: 0 }, { label: '是', value: 1 }] }, { prop: 'sort', label: '排序', type: 'number' },
    { prop: 'avatar', label: '头像', type: 'image' }, { prop: 'photos', label: '照片', type: 'images', limit: 9 },
    { prop: 'intro', label: '个人简介', type: 'textarea' }, { prop: 'talents', label: '才艺', type: 'textarea', rows: 2 }, { prop: 'honors', label: '战绩荣誉', type: 'textarea', help: '每行一条' }
  ],
  defaults: { status: 1, level: 1, weekdays: '1,2,3,4,5,6,7', timeStart: '10:00', timeEnd: '22:00', recommend: 0, sort: 0, abilitySkill: 80, abilityCoop: 80, abilityTeach: 80, abilityMind: 80 },
  detail: [
    { prop: 'name', label: '展示名' }, { prop: 'memberName', label: '会员' }, { prop: 'level', label: '等级', dict: 'gd_coach_level' }, { prop: 'applyLevel', label: '申请等级', dict: 'gd_coach_level' },
    { prop: 'levelName', label: '收费档' }, { prop: 'priceHour', label: '每小时(元)' }, { prop: 'status', label: '状态', dict: 'gd_coach_status' }, { prop: 'playYears', label: '掼蛋年限' },
    { prop: 'city', label: '城市' }, { prop: 'areas', label: '陪打区域' }, { prop: 'weekdays', label: '可约星期' }, { prop: 'timeStart', label: '可约时段', formatter: r => r.timeStart + ' - ' + r.timeEnd },
    { prop: 'skills', label: '擅长' }, { prop: 'abilitySkill', label: '能力', formatter: r => `牌技 ${r.abilitySkill ?? '-'} · 配合 ${r.abilityCoop ?? '-'} · 讲解 ${r.abilityTeach ?? '-'} · 心态 ${r.abilityMind ?? '-'}` },
    { prop: 'rating', label: '评分', formatter: r => `${r.rating}（${r.ratingCount} 条评价）` }, { prop: 'orderCount', label: '完成单数' },
    { prop: 'auditRemark', label: '审核意见', long: true }, { prop: 'avatar', label: '头像', type: 'image' }, { prop: 'photos', label: '照片', type: 'images' },
    { prop: 'intro', label: '简介', long: true }, { prop: 'talents', label: '才艺', long: true }, { prop: 'honors', label: '战绩荣誉', long: true }
  ],
  actions: [
    { label: '通过', perm: 'gd:coach:audit', type: 'success', show: r => r.status === 0 || (r.level && r.applyLevel && r.level !== r.applyLevel), click: audit(true) },
    { label: '驳回', perm: 'gd:coach:audit', type: 'danger', show: r => r.status === 0 || (r.level && r.applyLevel && r.level !== r.applyLevel), click: audit(false) }
  ]
}
</script>
