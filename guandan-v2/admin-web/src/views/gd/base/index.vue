<template>
  <CrudPage ref="crud" :config="config">
  </CrudPage>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()

const config = {
  title: '基地', api: '/admin/gd/base', perm: 'gd:base', importable: true, nameField: 'name',
  help: '官方录入基地名称、地址、经纬度；入驻申请审核通过后也会自动生成基地。经纬度用于H5“附近基地”距离计算，可在地图坐标拾取工具中获取。',
  search: [
    { prop: 'name', label: '基地名称' }, { prop: 'city', label: '城市' }, { prop: 'status', label: '营业状态', type: 'dict', dict: 'gd_base_status' },
    { prop: 'recommend', label: '首页推荐', type: 'dict', dict: 'sys_yes_no' }, { prop: 'source', label: '来源', type: 'dict', dict: 'gd_base_source' },
    { prop: 'address', label: '地址' }, { prop: 'createTime', label: '创建时间', type: 'daterange' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 }, { prop: 'cover', label: '封面', type: 'image', minWidth: 70 }, { prop: 'name', label: '基地名称', link: true, minWidth: 170 },
    { prop: 'city', label: '城市', minWidth: 80 }, { prop: 'address', label: '地址', minWidth: 200 }, { prop: 'tableCount', label: '牌桌', minWidth: 70 },
    { prop: 'ownerName', label: '负责人', sortable: false }, { prop: 'status', label: '状态', dict: 'gd_base_status', minWidth: 80 },
    { prop: 'recommend', label: '推荐', dict: 'sys_yes_no', minWidth: 70 }, { prop: 'source', label: '来源', dict: 'gd_base_source', minWidth: 90 }, { prop: 'createTime', label: '创建时间', minWidth: 160 }
  ],
  form: [
    { prop: 'name', label: '基地名称', required: true }, { prop: 'city', label: '城市', required: true },
    { prop: 'address', label: '详细地址', required: true, span: 24 },
    { prop: 'longitude', label: '经度', type: 'number', precision: 6, min: -180, max: 180, step: 0.0001, required: true, help: '经纬度可通过地图坐标拾取器获取，如南京新街口 118.784011, 32.040973' },
    { prop: 'latitude', label: '纬度', type: 'number', precision: 6, min: -90, max: 90, step: 0.0001, required: true },
    { prop: 'contact', label: '联系人' }, { prop: 'phone', label: '联系电话' }, { prop: 'businessHours', label: '营业时间', placeholder: '如 10:00-23:00' },
    { prop: 'feeMode', label: '台费方式', type: 'radio', dict: 'gd_fee_mode', help: '按小时：取牌桌每小时价格；按局：取下方每局价格。到店签到后由馆长结算' },
    { prop: 'gamePrice', label: '每局台费(元)', type: 'number', min: 0, precision: 2, show: f => f.feeMode === 2 },
    { prop: 'tableCount', label: '牌桌数', type: 'number' },
    { prop: 'bookingSlots', label: '预约时段', placeholder: '如 10:00-14:00,14:00-18:00,18:00-22:00', help: '用户在 H5 按这些时段预约牌桌，逗号分隔；留空使用参数“默认预约时段”。牌桌在“牌桌管理”中维护' },
    { prop: 'ownerId', label: '负责人会员', type: 'member', help: '负责人可在H5“我的-基地核销”为会员扫码核销' },
    { prop: 'orgId', label: '所属组织', type: 'org', help: '选填：归属俱乐部或连锁门店（一个组织可挂载多个基地）' },
    { prop: 'sort', label: '排序', type: 'number' }, { prop: 'status', label: '营业状态', type: 'radio', dict: 'gd_base_status' },
    { prop: 'recommend', label: '首页推荐', type: 'radio', dict: 'sys_yes_no' }, { prop: 'cover', label: '封面', type: 'image' },
    { prop: 'images', label: '场地图片', type: 'images' }, { prop: 'intro', label: '基地介绍', type: 'textarea' }
  ],
  detail: [
    { prop: 'id', label: 'ID' }, { prop: 'name', label: '基地名称' }, { prop: 'city', label: '城市' }, { prop: 'address', label: '地址' },
    { prop: 'longitude', label: '经度' }, { prop: 'latitude', label: '纬度' }, { prop: 'contact', label: '联系人' }, { prop: 'phone', label: '电话' },
    { prop: 'businessHours', label: '营业时间' }, { prop: 'feeMode', label: '台费方式', dict: 'gd_fee_mode' }, { prop: 'gamePrice', label: '每局台费' }, { prop: 'tableCount', label: '牌桌数' }, { prop: 'bookingSlots', label: '预约时段' }, { prop: 'ownerName', label: '负责人' },
    { prop: 'status', label: '营业状态', dict: 'gd_base_status' }, { prop: 'recommend', label: '首页推荐', dict: 'sys_yes_no' }, { prop: 'source', label: '来源', dict: 'gd_base_source' },
    { prop: 'cover', label: '封面', type: 'image' }, { prop: 'images', label: '场地图片', type: 'images' }, { prop: 'intro', label: '介绍', long: true }
  ],
  defaults: { status: 0, recommend: 0, sort: 0, tableCount: 10 }
}
</script>
