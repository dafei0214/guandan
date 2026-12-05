<template>
  <CrudPage :config="config">
    <template #form-skus="{ form }">
      <div class="skus">
        <el-table :data="form.skus" size="small" border>
          <el-table-column label="规格名称" min-width="160"><template #default="{ row }"><el-input v-model="row.specName" placeholder="如 100×100cm 墨绿 / XL" maxlength="50" /></template></el-table-column>
          <el-table-column label="价格(元)" width="140"><template #default="{ row }"><el-input-number v-model="row.price" :min="0.01" :precision="2" controls-position="right" style="width:100%" /></template></el-table-column>
          <el-table-column label="库存" width="130"><template #default="{ row }"><el-input-number v-model="row.stock" :min="0" controls-position="right" style="width:100%" /></template></el-table-column>
          <el-table-column label="已售" width="70" prop="soldCount" />
          <el-table-column width="60" align="center"><template #default="{ $index }"><el-button link type="danger" icon="Delete" @click="form.skus.splice($index, 1)" /></template></el-table-column>
        </el-table>
        <el-button size="small" plain icon="Plus" style="margin-top:8px" @click="(form.skus ||= []).push({ specName: '', price: form.skus?.[0]?.price || 10, stock: 100 })">添加规格</el-button>
        <div class="tip">起售价取各规格最低价，总库存为各规格之和，保存时自动计算。</div>
      </div>
    </template>
  </CrudPage>
</template>

<script setup>
import { reactive } from 'vue'
import CrudPage from '@/components/CrudPage.vue'
import { get } from '@/api/request'

const cats = reactive([])
get('/admin/gd/shopCategory/list').then(r => { cats.push(...(r.data || []).map(c => ({ label: c.name, value: c.id }))) })
const config = {
  title: '商城商品', api: '/admin/gd/shopGoods', perm: 'gd:shopGoods', nameField: 'name', formWidth: '920px',
  help: '平台自营的掼蛋供应商城：桌布、扑克牌、报牌器、计分器、山城约掼 IP 商品、工作服、海报/LOGO/广告贴等。\n每个商品至少一个规格，按规格设置价格与库存；会员下单即锁定库存，超时未支付或取消时自动释放。打“山城约掼IP”标签的商品会在商城首页 IP 专区展示。',
  search: [{ prop: 'name', label: '商品名称' }, { prop: 'categoryId', label: '分类', type: 'select', options: () => cats }, { prop: 'fulfillType', label: '履约类型', type: 'dict', dict: 'gd_shop_fulfill' }, { prop: 'tag', label: '标签', type: 'dict', dict: 'gd_shop_tag' }, { prop: 'status', label: '状态', type: 'dict', dict: 'gd_shop_goods_status' }],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 60 }, { prop: 'cover', label: '封面', type: 'image', minWidth: 70 }, { prop: 'name', label: '商品名称', link: true, minWidth: 200 },
    { prop: 'categoryName', label: '分类', sortable: false, minWidth: 100 }, { prop: 'fulfillType', label: '履约', dict: 'gd_shop_fulfill', minWidth: 92 },
    { prop: 'price', label: '起售价', minWidth: 86, formatter: r => '¥' + r.price }, { prop: 'beanPrice', label: '可抵掼豆', minWidth: 86, formatter: r => r.beanPrice > 0 ? r.beanPrice + ' 豆' : '-' },
    { prop: 'skus', label: '规格', sortable: false, minWidth: 74, formatter: r => (r.skus?.length || 0) + ' 个' }, { prop: 'stock', label: '总库存', minWidth: 74 }, { prop: 'soldCount', label: '已售', minWidth: 66 },
    { prop: 'tag', label: '标签', dict: 'gd_shop_tag', minWidth: 100 }, { prop: 'recommend', label: '推荐', minWidth: 64, formatter: r => r.recommend ? '是' : '-' },
    { prop: 'status', label: '状态', dict: 'gd_shop_goods_status', minWidth: 76 }
  ],
  form: [
    { prop: 'name', label: '商品名称', required: true, maxlength: 100 }, { prop: 'categoryId', label: '分类', type: 'select', options: () => cats, required: true },
    { prop: 'subtitle', label: '卖点', maxlength: 200, span: 24 },
    { prop: 'fulfillType', label: '履约类型', type: 'dict', dict: 'gd_shop_fulfill', help: '1实物快递 / 2电子券核销 / 3赛事门票' },
    { prop: 'beanPrice', label: '可抵掼豆数', type: 'number', min: 0, help: '0 表示暂不支持掼豆抵扣' },
    { prop: 'originPrice', label: '划线价(元)', type: 'number', min: 0, precision: 2 }, { prop: 'unit', label: '单位', placeholder: '件/副/台/张' },
    { prop: 'tag', label: '标签', type: 'radio', dict: 'gd_shop_tag' }, { prop: 'recommend', label: '首页推荐', type: 'radio', options: [{ label: '否', value: 0 }, { label: '是', value: 1 }] },
    { prop: 'sort', label: '排序', type: 'number' }, { prop: 'status', label: '状态', type: 'radio', dict: 'gd_shop_goods_status' },
    { prop: 'skus', label: '规格与库存', type: 'slot', span: 24, required: true },
    { prop: 'cover', label: '封面', type: 'image' }, { prop: 'images', label: '轮播图', type: 'images', limit: 6 },
    { prop: 'detail', label: '商品详情', type: 'textarea', rows: 5 }
  ],
  defaults: { unit: '件', fulfillType: 1, beanPrice: 0, tag: 0, recommend: 0, sort: 0, status: 0, skus: [{ specName: '默认', price: 10, stock: 100 }] },
  detail: [
    { prop: 'name', label: '商品名称' }, { prop: 'categoryName', label: '分类' }, { prop: 'price', label: '起售价' }, { prop: 'originPrice', label: '划线价' },
    { prop: 'stock', label: '总库存' }, { prop: 'soldCount', label: '已售' }, { prop: 'tag', label: '标签', dict: 'gd_shop_tag' }, { prop: 'status', label: '状态', dict: 'gd_shop_goods_status' },
    { prop: 'skus', label: '规格', long: true, formatter: r => (r.skus || []).map(s => `${s.specName}：¥${s.price} · 库存 ${s.stock} · 已售 ${s.soldCount || 0}`).join('；') },
    { prop: 'subtitle', label: '卖点', long: true }, { prop: 'cover', label: '封面', type: 'image' }, { prop: 'images', label: '轮播图', type: 'images' }, { prop: 'detail', label: '详情', long: true }
  ]
}
</script>
<style scoped>
.skus { width: 100%; }
.tip { font-size: 12px; color: var(--el-text-color-secondary); margin-top: 4px; }
</style>
