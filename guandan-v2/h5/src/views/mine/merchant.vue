<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="loaded">
      <!-- 未入驻 / 被驳回：申请表 -->
      <template v-if="!m || m.status === 2">
        <div v-if="m" class="card card-pad warn">上次申请未通过：{{ m.auditRemark || '资料不完整' }}，请修改后重新提交。</div>
        <div class="intro card card-pad">
          <b>周边商家入驻</b>
          <div class="footnote">茶饮、牌具、餐饮等掼蛋周边商家可在平台上架商品。会员线上购买后到店出示核销码，平台按月汇总已核销订单，扣除 {{ commission }}% 服务费后结算给商家。</div>
        </div>
        <van-cell-group inset>
          <van-field v-model="f.name" label="商家名称" placeholder="如：茶语掼蛋茶饮" />
          <van-field label="经营类目" is-link readonly :model-value="dictLabel(dict, 'gd_merchant_category', f.category)" placeholder="请选择" @click="showCat = true" />
          <van-field v-model="f.contact" label="联系人" />
          <van-field v-model="f.phone" label="联系电话" type="tel" />
          <van-field v-model="f.city" label="城市" placeholder="如：南京" />
          <van-field v-model="f.address" label="地址" />
          <van-field v-model="f.settleAccount" label="结算账户" placeholder="开户行 + 账号，或支付宝账号" />
          <van-field v-model="f.intro" label="商家介绍" type="textarea" rows="2" autosize />
        </van-cell-group>
        <div style="padding:16px"><van-button round block type="primary" :loading="busy" @click="apply">提交入驻申请</van-button></div>
        <van-popup v-model:show="showCat" round position="bottom">
          <van-picker :columns="dict.gd_merchant_category || []" @confirm="({ selectedValues }) => { f.category = selectedValues[0]; showCat = false }" @cancel="showCat = false" />
        </van-popup>
      </template>
      <!-- 审核中 / 停用 -->
      <van-empty v-else-if="m.status !== 1" :image="m.status === 0 ? 'search' : 'error'" :description="m.status === 0 ? `「${m.name}」入驻申请审核中，结果会通过消息通知你` : `「${m.name}」已暂停营业，请联系平台`" />
      <!-- 工作台 -->
      <template v-else>
        <div class="hero">
          <div class="nm">{{ m.name }}</div>
          <div class="stats">
            <div><b>{{ w.todayCount }}</b><span>今日核销</span></div>
            <div><b>{{ money(w.todayAmount) }}</b><span>今日核销额</span></div>
            <div><b>{{ w.unusedCount }}</b><span>待核销</span></div>
            <div><b>{{ money(w.unsettledAmount) }}</b><span>待结算</span></div>
          </div>
        </div>
        <div class="segment" style="margin-top:12px">
          <div :class="{ on: tab === 'v' }" @click="tab = 'v'">核销</div>
          <div :class="{ on: tab === 'g' }" @click="tab = 'g'">商品</div>
          <div :class="{ on: tab === 'o' }" @click="tab = 'o'">订单</div>
          <div :class="{ on: tab === 's' }" @click="tab = 's'">结算</div>
        </div>
        <template v-if="tab === 'v'">
          <div class="card card-pad">
            <div class="caption" style="margin-bottom:8px">输入顾客出示的 8 位核销码</div>
            <div class="inp">
              <van-field v-model="code" type="digit" maxlength="8" placeholder="核销码" class="cf" @keyup.enter="lookup" />
              <van-button round type="primary" :disabled="code.length < 8" @click="lookup">查询</van-button>
            </div>
          </div>
          <div v-if="found" class="card card-pad">
            <div class="top"><b>{{ found.goodsName }} × {{ found.quantity }}</b><b class="red">¥{{ Number(found.amount) }}</b></div>
            <div class="footnote">订单 {{ found.orderNo }} · {{ fmt(found.payTime) }} 支付</div>
            <div v-if="found.verifyStatus === 1" class="footnote">已于 {{ fmt(found.verifyTime) }} 核销</div>
            <van-button v-if="found.verifyStatus === 0 && found.payStatus === 1" round block type="primary" style="margin-top:12px" :loading="busy" @click="verify">确认核销</van-button>
            <van-button v-else round block disabled style="margin-top:12px">{{ found.payStatus === 3 ? '已退款' : found.verifyStatus === 1 ? '已核销' : '已过期' }}</van-button>
          </div>
        </template>
        <template v-else-if="tab === 'g'">
          <div v-for="g in w.goods" :key="g.id" class="card card-pad gd">
            <div class="main">
              <div><b>{{ g.name }}</b></div>
              <div class="footnote">¥{{ Number(g.price) }} · 库存 {{ g.stock }} · 已售 {{ g.soldCount || 0 }}</div>
              <div class="tags">
                <span class="chip" :class="['orange', 'green', 'red'][g.auditStatus]">{{ ['审核中', '已通过', '未通过'][g.auditStatus] }}</span>
                <span v-if="g.auditStatus === 1" class="chip" :class="g.status === 0 ? 'blue' : 'gray'">{{ g.status === 0 ? '在售' : '已下架' }}</span>
              </div>
              <div v-if="g.auditStatus === 2 && g.auditRemark" class="footnote red">{{ g.auditRemark }}</div>
            </div>
            <div class="gb">
              <van-button size="small" round plain @click="edit(g)">编辑</van-button>
              <van-button v-if="g.auditStatus === 1" size="small" round plain type="primary" @click="toggle(g)">{{ g.status === 0 ? '下架' : '上架' }}</van-button>
            </div>
          </div>
          <van-empty v-if="!w.goods.length" description="还没有商品" />
          <div style="padding:0 16px 16px"><van-button round block type="primary" icon="plus" @click="edit(null)">新增商品</van-button></div>
        </template>
        <template v-else-if="tab === 'o'">
          <div class="card">
            <div v-for="o in w.orders" :key="o.id" class="row">
              <div class="main"><div class="ellipsis"><b>{{ o.goodsName }}</b> × {{ o.quantity }}</div><div class="footnote">{{ o.memberName }} · {{ fmt(o.payTime || o.createTime) }}</div></div>
              <div class="rt"><b>¥{{ Number(o.amount) }}</b><div class="footnote">{{ o.payStatus === 3 ? '已退款' : ['待核销', '已核销', '已过期'][o.verifyStatus] }}</div></div>
            </div>
            <van-empty v-if="!w.orders.length" description="暂无订单" />
          </div>
        </template>
        <template v-else>
          <div class="card card-pad caption">每月 1 日自动汇总上月已核销订单生成结算单，平台服务费 {{ m.commissionRate ?? commission }}%，打款到：{{ m.settleAccount || '未填写结算账户' }}</div>
          <div class="card">
            <div v-for="s in w.settlements" :key="s.id" class="row">
              <div class="main"><b>{{ s.period }}</b><div class="footnote">{{ s.orderCount }} 笔 · 核销 ¥{{ money(s.grossAmount) }} · 服务费 ¥{{ money(s.commissionAmount) }}</div></div>
              <div class="rt"><b>¥{{ money(s.netAmount) }}</b><div><span class="chip" :class="s.status === 1 ? 'green' : 'orange'">{{ s.status === 1 ? '已打款' : '待打款' }}</span></div></div>
            </div>
            <van-empty v-if="!w.settlements.length" description="暂无结算单" />
          </div>
        </template>
      </template>
    </template>
    <van-popup v-model:show="showGoods" round position="bottom" closeable>
      <div class="pop">
        <div class="ptitle">{{ g.id ? '编辑商品' : '新增商品' }}</div>
        <van-cell-group inset style="margin:0">
          <van-field v-model="g.name" label="商品名称" placeholder="如：碧螺春一壶（4人）" />
          <van-field v-model="g.price" label="售价" type="number" />
          <van-field v-model="g.originPrice" label="原价" type="number" placeholder="选填" />
          <van-field v-model="g.stock" label="库存" type="digit" />
          <van-field v-model="g.validDays" label="有效天数" type="digit" placeholder="购买后多少天内核销" />
          <van-field v-model="g.description" label="商品说明" type="textarea" rows="2" autosize />
        </van-cell-group>
        <p class="footnote" style="margin:10px 4px">修改后需平台重新审核，审核通过后再上架。</p>
        <van-button round block type="primary" :loading="busy" @click="saveGoods">提交审核</van-button>
      </div>
    </van-popup>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { fmt, useDict, dictLabel } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const dict = useDict('gd_merchant_category')
const loaded = ref(false), w = ref({}), tab = ref('v'), busy = ref(false), showCat = ref(false), showGoods = ref(false)
const code = ref(''), found = ref(null), commission = ref(10)
const f = reactive({ name: '', category: 1, contact: '', phone: '', city: '', address: '', settleAccount: '', intro: '' })
const g = ref({})
const m = computed(() => w.value.merchant)
const money = v => Number(v || 0).toFixed(2)
async function load() {
  w.value = (await get('/app/merchant/workbench')).data; loaded.value = true
  if (m.value?.status === 2) Object.assign(f, m.value)
}
async function apply() {
  if (!f.name || !f.contact || !f.phone) return showToast('请填写商家名称、联系人和电话')
  busy.value = true
  try { const r = await post('/app/merchant/apply', { ...f, id: m.value?.status === 2 ? m.value.id : undefined }); showSuccessToast(r.msg); load() } finally { busy.value = false }
}
async function lookup() { found.value = (await post('/app/merchant/lookup', { code: code.value })).data }
async function verify() {
  await showConfirmDialog({ title: '确认核销', message: `${found.value.goodsName} × ${found.value.quantity}，¥${Number(found.value.amount)}` })
  busy.value = true
  try { const r = await post('/app/merchant/verify', { code: code.value }); showSuccessToast(r.msg); code.value = ''; found.value = null; load() } finally { busy.value = false }
}
function edit(x) { g.value = x ? { ...x } : { name: '', price: '', originPrice: '', stock: 100, validDays: 30, description: '' }; showGoods.value = true }
async function saveGoods() {
  if (!g.value.name || !g.value.price) return showToast('请填写商品名称和售价')
  busy.value = true
  try { const r = await post('/app/merchant/goods', g.value); showSuccessToast(r.msg); showGoods.value = false; load() } finally { busy.value = false }
}
async function toggle(x) { const r = await post(`/app/merchant/goods/${x.id}/status?status=${x.status === 0 ? 1 : 0}`); showSuccessToast(r.msg); load() }
onMounted(load)
</script>
<style scoped>
.warn { color: var(--ios-red); font-size: 14px; margin-top: 12px; }
.intro { margin-top: 12px; display: flex; flex-direction: column; gap: 6px; }
.hero { margin: 12px 16px 0; border-radius: 18px; padding: 16px; color: #fff; background: linear-gradient(135deg, #ff9500, #ff3b30); }
.nm { font-size: 18px; font-weight: 700; }
.stats { display: grid; grid-template-columns: repeat(4, 1fr); margin-top: 12px; text-align: center; }
.stats b { display: block; font-size: 18px; font-variant-numeric: tabular-nums; } .stats span { font-size: 11px; opacity: .9; }
.inp { display: flex; gap: 8px; align-items: center; } .cf { flex: 1; background: var(--ios-bg); border-radius: 10px; }
.top { display: flex; justify-content: space-between; gap: 8px; } .red { color: var(--ios-red); }
.gd { display: flex; gap: 10px; align-items: center; }
.main { flex: 1; min-width: 0; }
.tags { display: flex; gap: 6px; margin-top: 4px; }
.gb { display: flex; flex-direction: column; gap: 6px; flex-shrink: 0; }
.row { display: flex; align-items: center; gap: 10px; padding: 12px 16px; position: relative; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.rt { text-align: right; flex-shrink: 0; }
.pop { padding: 22px 16px calc(16px + env(safe-area-inset-bottom)); }
.ptitle { font-size: 17px; font-weight: 600; text-align: center; margin-bottom: 14px; }
</style>
