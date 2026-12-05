<template>
  <div class="page no-tab">
    <NavBar title="退款规则与隐私合规" />
    <div class="bd-card">
      <div class="bd-t"><van-icon name="certificate" /> 官方合规与标准边界声明</div>
      <p>{{ comp.boundary }}</p>
      <div class="bd-tags">
        <span>主标准：{{ comp.rankStandard === 'GB-GP-18' ? 'GB-GP 18级双轨' : 'SPX 1~9段' }}</span>
        <span>掼豆不可提现</span>
        <span>未满 {{ comp.blockUnderAge }} 岁限消</span>
      </div>
    </div>

    <div class="section-title">预收款退款规则（实时同步后台配置）</div>
    <van-collapse v-model="open" inset>
      <van-collapse-item v-for="r in comp.refundRules" :key="r.bizType" :name="r.bizType">
        <template #title>
          <b>{{ r.bizName }}</b>
          <div class="footnote" style="margin-top:2px">{{ r.summaryLine }}</div>
        </template>
        <div class="r-meta">
          <span>免费退：开场前 <b>{{ r.freeHoursBefore }}h</b></span>
          <span v-if="r.partialRate > 0">部分退：{{ r.partialRate }}%</span>
          <span>到账：{{ r.arrivalDesc }}</span>
        </div>
        <pre class="r-txt">{{ r.ruleText }}</pre>
        <div class="r-bean"><van-icon name="gold-coin-o" /> {{ r.beanRevertTip }}</div>
      </van-collapse-item>
    </van-collapse>

    <div class="section-title">个人信息收集逐项用途清单</div>
    <div class="card">
      <div v-for="(p, idx) in comp.privacyItems" :key="idx" class="p-row">
        <div class="p-hd"><b>{{ p.item }}</b><span class="p-sc">{{ p.scope }}</span></div>
        <div class="p-desc"><b>用途：</b>{{ p.purpose }}</div>
        <div class="footnote"><b>留存：</b>{{ p.retention }}</div>
      </div>
    </div>
    <div style="height:28px" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useComplianceStore } from '@/store/compliance'
import NavBar from '@/components/NavBar.vue'

const comp = useComplianceStore()
const open = ref(['EVENT'])
onMounted(() => comp.load(true))
</script>

<style scoped>
.bd-card { margin: 12px 16px 0; padding: 14px 16px; border-radius: 14px; color: #fef3c7; background: linear-gradient(135deg, #7f1d1d, #450a0a); }
.bd-t { font-size: 14px; font-weight: 800; display: flex; align-items: center; gap: 6px; margin-bottom: 6px; }
.bd-card p { margin: 0; font-size: 12.5px; line-height: 1.6; opacity: .94; }
.bd-tags { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 10px; }
.bd-tags span { font-size: 10.5px; padding: 2px 8px; border-radius: 99px; background: rgba(255,255,255,.16); color: #fde68a; }
.r-meta { display: flex; flex-wrap: wrap; gap: 10px; font-size: 11.5px; color: #991b1b; background: #fef2f2; padding: 6px 10px; border-radius: 8px; margin-bottom: 8px; }
.r-txt { white-space: pre-wrap; font-family: inherit; font-size: 12.5px; color: var(--ios-text-2); line-height: 1.6; margin: 0 0 8px; }
.r-bean { font-size: 11.5px; color: #b45309; background: #fffbeb; padding: 5px 8px; border-radius: 6px; }
.p-row { padding: 12px 16px; position: relative; }
.p-row + .p-row::before { content: ''; position: absolute; top: 0; left: 16px; right: 16px; border-top: .5px solid var(--ios-sep); }
.p-hd { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.p-sc { font-size: 11px; color: #1d4ed8; background: #eff6ff; padding: 1px 7px; border-radius: 99px; }
.p-desc { font-size: 12.5px; color: var(--ios-text-2); line-height: 1.5; margin-bottom: 2px; }
</style>
