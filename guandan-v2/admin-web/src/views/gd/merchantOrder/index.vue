<template>
  <CrudPage ref="crud" :config="config" />
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { post } from '@/api/request'
import CrudPage from '@/components/CrudPage.vue'

const crud = ref()
const config = {
  title: '引流核销订单',
  api: '/admin/gd/merchantOrder',
  perm: 'gd:merchantOrder',
  nameField: 'orderNo',
  noAdd: true,
  noEdit: true,
  help: '合作基地茶饮/套餐引流订单管理。支持输入 8 位核销码（如 MC884210）快速核销，或直接点击行内「核销」按钮完成到店核销；基地馆长仅可查看与核销本基地订单。',
  toolbar: [
    {
      label: '输码核销',
      type: 'primary',
      plain: false,
      icon: 'Finished',
      perm: 'gd:merchantOrder:verify',
      click: async ctx => {
        const { value } = await ElMessageBox.prompt('请输入会员出示的商家套餐核销码（如 MC884210）', '扫码 / 输码核销', {
          inputPlaceholder: 'MCxxxxxx',
          closeOnClickModal: false
        })
        if (!value?.trim()) return
        const res = await post('/admin/gd/merchantOrder/verify', { verifyCode: value.trim() })
        ElMessage.success(res.msg || '核销成功')
        ctx.load()
      }
    }
  ],
  search: [
    { prop: 'orderNo', label: '订单号' },
    { prop: 'verifyCode', label: '核销码' },
    { prop: 'baseId', label: '核销基地', type: 'base' },
    { prop: 'status', label: '订单状态', type: 'dict', dict: 'gd_merchant_order_status' }
  ],
  columns: [
    { prop: 'id', label: 'ID', link: true, minWidth: 60 },
    { prop: 'orderNo', label: '订单号', link: true, minWidth: 158 },
    { prop: 'verifyCode', label: '核销码', minWidth: 105 },
    { prop: 'itemName', label: '商品/套餐', minWidth: 180 },
    { prop: 'baseName', label: '核销基地', sortable: false, minWidth: 150 },
    { prop: 'memberName', label: '会员', sortable: false, minWidth: 100 },
    { prop: 'quantity', label: '份数', minWidth: 64, align: 'center' },
    { prop: 'payAmount', label: '实付', type: 'money', minWidth: 82 },
    { prop: 'status', label: '状态', dict: 'gd_merchant_order_status', minWidth: 88 },
    { prop: 'verifyTime', label: '核销时间', minWidth: 150 },
    { prop: 'createTime', label: '下单时间', minWidth: 150 }
  ],
  actions: [
    {
      label: '核销',
      type: 'success',
      perm: 'gd:merchantOrder:verify',
      show: r => r.status === 1,
      click: async (r, ctx) => {
        await ElMessageBox.confirm(`确认核销【${r.itemName}】×${r.quantity}（核销码：${r.verifyCode}）？`, '到店核销', { closeOnClickModal: false })
        await post('/admin/gd/merchantOrder/verify', { id: r.id })
        ElMessage.success('核销成功')
        ctx.load()
      }
    },
    {
      label: '退款',
      type: 'warning',
      perm: 'gd:merchantOrder:refund',
      show: r => r.status === 1,
      click: async (r, ctx) => {
        await ElMessageBox.confirm(`确认对订单【${r.orderNo}】模拟原路退款 ¥${r.payAmount} 并回退库存？`, '订单退款', { closeOnClickModal: false })
        await post(`/admin/gd/merchantOrder/${r.id}/refund`, {})
        ElMessage.success('退款成功')
        ctx.load()
      }
    }
  ]
}
</script>
