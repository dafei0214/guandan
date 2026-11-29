<template>
  <div class="h5-container">
    <van-nav-bar title="会员中心与基地次卡" left-arrow @click-left="router.back()" />

    <div style="padding: 14px 14px 30px">
      <!-- 双卡对比：985元畅打年卡 / 211元竞技季卡 -->
      <div class="card-grid">
        <div class="vip-card card-211" :class="{ selected: selectedCard === 'CARD_211' }" @click="selectedCard = 'CARD_211'">
          <div class="vc-badge">季卡 · 90天</div>
          <div class="vc-name">211 竞技季卡</div>
          <div class="vc-price">¥<span>211</span></div>
          <div class="vc-desc">各官方合作基地默认获赠 5 次免费体验</div>
        </div>

        <div class="vip-card card-985" :class="{ selected: selectedCard === 'CARD_985' }" @click="selectedCard = 'CARD_985'">
          <div class="vc-badge gold">年卡 · 365天 · 推荐</div>
          <div class="vc-name">985 畅打年卡</div>
          <div class="vc-price">¥<span>985</span></div>
          <div class="vc-desc">各官方合作基地默认获赠 12 次免费体验</div>
        </div>
      </div>

      <button class="ios-btn-primary" style="margin-top: 12px" :disabled="buying" @click="buyNow">
        {{ buying ? '正在开通...' : `立即开通 ${selectedCard === 'CARD_985' ? '985元畅打年卡' : '211元竞技季卡'}` }}
      </button>

      <!-- 按基地维度展示剩余免费次数 -->
      <div class="ios-section-title">
        <span>按合作基地剩余免费次数</span>
        <span class="ios-pill green">总剩 {{ totalRemaining }} 次</span>
      </div>

      <div v-if="quotas.length === 0" class="ios-card" style="text-align: center; color: var(--ios-muted); padding: 26px">
        开通 211 或 985 会员卡后，此处将按合作基地维度展示您的剩余免费核销次数
      </div>

      <div v-else class="quota-list">
        <div v-for="q in quotas" :key="q.id" class="ios-card quota-row">
          <div class="q-left">
            <b class="q-base">{{ q.baseName }}</b>
            <div class="q-meta">总配额 {{ q.totalTimes }} 次 · 已核销 {{ q.usedTimes }} 次</div>
            <div class="q-bar">
              <div class="q-bar-fill" :style="{ width: Math.min(100, Math.round((q.remainingTimes / Math.max(1, q.totalTimes)) * 100)) + '%' }"></div>
            </div>
          </div>
          <div class="q-right">
            <div class="q-remain"><b>{{ q.remainingTimes }}</b><span>次</span></div>
            <button class="qr-btn" @click="showVerifyCode(q)">核销码</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 基地扫码核销凭证弹窗 -->
    <van-popup v-model:show="qrShow" round :style="{ width: '82%', maxWidth: '340px', padding: '22px 18px', textAlign: 'center' }">
      <div v-if="activeQuota">
        <div style="font-size: 16px; font-weight: 800">{{ activeQuota.baseName }}</div>
        <div style="font-size: 12px; color: var(--ios-secondary); margin: 4px 0 14px">请向基地馆长出示此核销凭证码</div>
        <div class="qr-box">
          <div class="qr-code-txt">HX-{{ activeQuota.userId }}-{{ activeQuota.baseId }}</div>
          <div style="font-size: 11px; color: var(--ios-muted); margin-top: 6px">本基地剩余免费次数：{{ activeQuota.remainingTimes }} 次</div>
        </div>
        <button class="ios-btn-primary" style="margin-top: 14px" @click="qrShow = false">完成</button>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import request from '@/utils/request'

const router = useRouter()
const selectedCard = ref<'CARD_211' | 'CARD_985'>('CARD_985')
const buying = ref(false)
const quotas = ref<any[]>([])
const totalRemaining = ref(0)
const qrShow = ref(false)
const activeQuota = ref<any>(null)

async function loadData() {
  const res: any = await request.get('/h5/my/profile')
  quotas.value = res.data?.quotas || []
  totalRemaining.value = res.data?.totalRemainingTimes || 0
}

async function buyNow() {
  const label = selectedCard.value === 'CARD_985' ? '985元竞技畅打年卡' : '211元竞技季卡'
  await showConfirmDialog({
    title: '确认开通会员卡',
    message: `确认开通「${label}」吗？开通后系统将立即按全部在营合作基地维度自动派发免费体验次数。`
  })
  buying.value = true
  try {
    const res: any = await request.post('/biz/member-orders/purchase', {
      cardType: selectedCard.value,
      payChannel: 'WECHAT'
    })
    showSuccessToast(res.message || '会员开通成功')
    await loadData()
  } finally {
    buying.value = false
  }
}

function showVerifyCode(q: any) {
  activeQuota.value = q
  qrShow.value = true
}

onMounted(loadData)
</script>

<style scoped>
.card-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.vip-card {
  border-radius: 18px; padding: 14px; cursor: pointer; transition: transform 0.15s, box-shadow 0.15s;
  border: 2px solid transparent;
}
.vip-card.selected { transform: translateY(-2px); border-color: var(--ios-blue); box-shadow: 0 8px 24px rgba(0, 122, 255, 0.22); }
.card-211 { background: linear-gradient(145deg, #e2e8f0, #cbd5e1); color: #0f172a; }
.card-985 { background: linear-gradient(145deg, #171717, #3d2f14); color: #fef3c7; }
.vc-badge {
  display: inline-block; font-size: 10.5px; font-weight: 700; padding: 2px 8px; border-radius: 999px;
  background: rgba(15, 23, 42, 0.12);
}
.vc-badge.gold { background: rgba(251, 191, 36, 0.24); color: #fde68a; }
.vc-name { font-size: 15px; font-weight: 800; margin-top: 8px; }
.vc-price { font-size: 13px; margin: 6px 0; }
.vc-price span { font-size: 26px; font-weight: 900; }
.vc-desc { font-size: 11px; opacity: 0.82; line-height: 1.45; }

.quota-list { display: flex; flex-direction: column; gap: 10px; }
.quota-row { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.q-left { flex: 1; min-width: 0; }
.q-base { font-size: 14.5px; display: block; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.q-meta { font-size: 11.5px; color: var(--ios-secondary); margin: 4px 0 7px; }
.q-bar { height: 6px; border-radius: 999px; background: var(--ios-card-2); overflow: hidden; }
.q-bar-fill { height: 100%; border-radius: 999px; background: linear-gradient(90deg, #007aff, #34c759); }
.q-right { text-align: right; flex-shrink: 0; }
.q-remain b { font-size: 20px; color: var(--ios-blue); }
.q-remain span { font-size: 11px; color: var(--ios-muted); margin-left: 2px; }
.qr-btn {
  margin-top: 4px; border: none; background: var(--ios-card-2); color: var(--ios-label);
  border-radius: 8px; padding: 4px 10px; font-size: 11.5px; font-weight: 600; cursor: pointer;
}
.qr-box {
  padding: 22px 14px; border-radius: 16px; background: var(--ios-card-2);
  border: 1px dashed var(--ios-blue);
}
.qr-code-txt { font-size: 22px; font-weight: 900; letter-spacing: 2px; color: var(--ios-blue); }
</style>
