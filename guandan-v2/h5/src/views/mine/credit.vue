<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="d">
      <div class="card card-pad hero">
        <div class="ring" :style="{ '--p': d.score, '--c': color }"><b>{{ d.score }}</b><span>信用分</span></div>
        <div class="lv" :style="{ color }">{{ level }}</div>
        <div class="caption">{{ desc }}</div>
      </div>
      <div class="section-title">信用规则</div>
      <div class="card card-pad rules">
        <div><span>发起人标记“未到场”</span><b class="r">-{{ r.noShow }}</b></div>
        <div><span>开局前 {{ r.lateQuitHours }} 小时内退出约局</span><b class="r">-{{ r.lateQuit }}</b></div>
        <div><span>按时完成满员约局</span><b class="g">+{{ r.complete }}</b></div>
        <div><span>发起约局需信用分</span><b>≥ {{ r.minCreate }}</b></div>
        <div><span>报名约局需信用分</span><b>≥ {{ r.minJoin }}</b></div>
        <p class="footnote">满分 100。扣分后 {{ r.appealDays }} 天内可申诉，平台核实后退回。</p>
      </div>
      <div class="section-title">信用记录</div>
      <div class="card">
        <div v-for="l in d.logs" :key="l.id" class="log">
          <div class="main">
            <div class="ellipsis">{{ l.reason }}</div>
            <div class="footnote">{{ fmt(l.createTime) }} · 变动后 {{ l.afterScore }}<span v-if="l.status" class="st" :class="'s' + l.status"> · {{ ST[l.status] }}</span></div>
            <div v-if="l.handleRemark" class="footnote">处理意见：{{ l.handleRemark }}</div>
          </div>
          <div class="rt">
            <b :class="l.changeScore > 0 ? 'g' : 'r'">{{ l.changeScore > 0 ? '+' : '' }}{{ l.changeScore }}</b>
            <van-button v-if="canAppeal(l)" size="mini" round plain type="primary" @click="openAppeal(l)">申诉</van-button>
          </div>
        </div>
        <van-empty v-if="!d.logs.length" description="暂无信用记录，保持守约哦" />
      </div>
    </template>
    <van-dialog v-model:show="show" title="信用申诉" show-cancel-button confirm-button-text="提交申诉" :before-close="submit">
      <div class="caption" style="padding:8px 20px 0">{{ cur?.reason }}</div>
      <van-field v-model="reason" type="textarea" rows="3" maxlength="200" show-word-limit placeholder="请说明情况，如：已到场但发起人未看到，可提供基地核销记录" />
    </van-dialog>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const ST = { 1: '申诉中', 2: '申诉通过', 3: '申诉驳回' }
const d = ref(null), show = ref(false), cur = ref(null), reason = ref('')
const r = computed(() => d.value?.rules || {})
const color = computed(() => (d.value.score >= 90 ? '#34c759' : d.value.score >= r.value.minCreate ? '#ff9500' : '#ff3b30'))
const level = computed(() => (d.value.score >= 90 ? '信用极好' : d.value.score >= r.value.minCreate ? '信用良好' : d.value.score >= r.value.minJoin ? '信用一般 · 暂不能发起约局' : '信用较差 · 暂不能报名约局'))
const desc = computed(() => (d.value.score >= r.value.minCreate ? '守约的你，是大家最想约的搭子' : '按时完成约局可逐步恢复信用分；如被误判，可对记录发起申诉'))
const canAppeal = l => l.status === 0 && l.changeScore < 0 && (l.creditType === 1 || l.creditType === 2) && dayjs(l.createTime).add(r.value.appealDays || 7, 'day').isAfter(dayjs())
function openAppeal(l) { cur.value = l; reason.value = ''; show.value = true }
async function submit(action) {
  if (action !== 'confirm') return true
  if (!reason.value.trim()) { showToast('请填写申诉理由'); return false }
  try { const res = await post(`/app/credit/${cur.value.id}/appeal`, { reason: reason.value }); showSuccessToast(res.msg); load(); return true } catch { return false }
}
async function load() { d.value = (await get('/app/credit')).data }
onMounted(load)
</script>
<style scoped>
.hero { display: flex; flex-direction: column; align-items: center; gap: 6px; padding: 24px 16px; margin-top: 12px; }
.ring { width: 132px; height: 132px; border-radius: 50%; display: flex; flex-direction: column; align-items: center; justify-content: center; position: relative;
  background: conic-gradient(var(--c) calc(var(--p) * 1%), var(--ios-fill) 0); }
.ring::before { content: ''; position: absolute; inset: 10px; border-radius: 50%; background: var(--ios-card); }
.ring b, .ring span { position: relative; } .ring b { font-size: 40px; font-variant-numeric: tabular-nums; } .ring span { font-size: 12px; color: var(--ios-text-2); }
.lv { font-size: 17px; font-weight: 600; margin-top: 6px; }
.rules > div { display: flex; justify-content: space-between; padding: 7px 0; font-size: 15px; }
.rules p { margin: 8px 0 0; }
.r { color: var(--ios-red); } .g { color: var(--ios-green); }
.log { display: flex; gap: 10px; padding: 12px 16px; position: relative; align-items: center; }
.log + .log::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.main { flex: 1; min-width: 0; } .rt { display: flex; flex-direction: column; align-items: flex-end; gap: 4px; }
.rt b { font-size: 17px; font-variant-numeric: tabular-nums; }
.st.s1 { color: var(--ios-orange); } .st.s2 { color: var(--ios-green); } .st.s3 { color: var(--ios-red); }
</style>
