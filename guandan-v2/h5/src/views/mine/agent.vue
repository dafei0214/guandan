<template>
  <div class="page no-tab">
    <NavBar title="代理工作台" />
    <template v-if="d">
      <div class="hero">
        <div class="ht">
          <span class="badge">{{ d.agent.level === 1 ? '一级城市代理' : '二级区县/推广员' }}</span>
          <span class="reg">{{ d.agent.city }}{{ d.agent.district ? ' · ' + d.agent.district : '' }}</span>
        </div>
        <div class="hk">
          <div><b>{{ d.regionTotal }}</b><span>归属会员</span></div>
          <div><b>{{ d.regionMonth }}</b><span>本月新增</span></div>
          <div><b>{{ d.firstRate }}%</b><span>首单率</span></div>
          <div><b>{{ d.settledBeans }}</b><span>已入账豆</span></div>
        </div>
        <div class="hs">待入账推广掼豆：<b>{{ d.pendingBeans }}</b> 豆 · 满锁定期且未退款自动发放</div>
      </div>

      <van-tabs v-model:active="tab" sticky offset-top="46" color="var(--ios-red)" title-active-color="var(--ios-red)">
        <van-tab :title="`推广渠道(${d.channels.length})`" name="ch">
          <div style="padding:12px 16px 6px">
            <van-button round block plain type="primary" size="small" icon="plus" @click="chPop = true">新建渠道码（追踪各点位效果）</van-button>
          </div>
          <div v-for="ch in d.channels" :key="ch.id" class="card card-pad ccard">
            <div class="ctop">
              <div><b>{{ ch.name }}</b><div class="footnote">渠道码：{{ ch.code }} · 场景：{{ ch.scene }}</div></div>
              <div class="cacts">
                <van-button size="mini" round type="primary" plain @click="copyCh(ch)">复制链接</van-button>
                <van-button size="mini" round type="danger" plain icon="delete-o" @click="delCh(ch)" />
              </div>
            </div>
            <div class="cfunnel">
              <span>打开 <b>{{ ch.visitCount || 0 }}</b></span>
              <span>注册 <b>{{ ch.regCount || 0 }}</b></span>
              <span>首单 <b>{{ ch.orderCount || 0 }}</b></span>
            </div>
          </div>
          <van-empty v-if="!d.channels.length" description="还没有创建专属渠道码" />
        </van-tab>

        <van-tab :title="`区域会员(${d.regionTotal ?? d.members.length})`" name="mem">
          <div style="height:10px" />
          <div class="card">
            <div v-for="m in d.members" :key="m.memberId" class="row">
              <div class="rm">
                <div class="rn">{{ m.nickname }} <span class="footnote">{{ m.phone }}</span></div>
                <div class="footnote">{{ fmt(m.bindTime, 'YYYY-MM-DD') }} · {{ m.direct ? '直推' : '二级下线' }}<template v-if="m.channelCode"> · {{ m.channelCode }}</template></div>
              </div>
              <span class="chip" :class="m.firstOrderDone === 1 ? 'green' : 'gray'">{{ m.firstOrderDone === 1 ? '已首单' : '未首单' }}</span>
            </div>
            <van-empty v-if="!d.members.length" description="暂无归属会员（手机号已脱敏保护）" />
          </div>
        </van-tab>

        <van-tab v-if="d.agent.level === 1" :title="`二级代理(${d.l2List.length})`" name="l2">
          <template v-if="d.pendingL2Applies.length">
            <div class="section-title">待我初审的二级申请</div>
            <div v-for="ap in d.pendingL2Applies" :key="ap.id" class="card card-pad ccard">
              <div class="ctop">
                <div><b>{{ ap.realName }}</b> <span class="footnote">{{ ap.phone }}</span><div class="footnote">{{ ap.city }}{{ ap.district ? '·' + ap.district : '·不分区' }}</div></div>
              </div>
              <div v-if="ap.intro" class="caption">{{ ap.intro }}</div>
              <div style="display:flex;justify-content:flex-end;gap:8px">
                <van-button size="small" round plain @click="reviewL2(ap, false)">拒绝</van-button>
                <van-button size="small" round type="primary" @click="reviewL2(ap, true)">同意初审</van-button>
              </div>
            </div>
          </template>
          <div class="section-title">旗下二级代理列表</div>
          <div class="card">
            <div v-for="s in d.l2List" :key="s.id" class="row">
              <div class="rm">
                <div class="rn">{{ s.nickname }} <span class="footnote">{{ s.phone }}</span></div>
                <div class="footnote">{{ s.district }} · 会员 {{ s.teamCount }} · 首单 {{ s.firstCount }}</div>
              </div>
              <van-button size="mini" round :type="s.status === 0 ? 'warning' : 'success'" plain @click="toggleL2(s)">
                {{ s.status === 0 ? '停用' : '启用' }}
              </van-button>
            </div>
            <van-empty v-if="!d.l2List.length" description="暂无二级代理" />
          </div>
        </van-tab>
      </van-tabs>
    </template>

    <van-empty v-else-if="loaded" description="您当前不是在营代理">
      <van-button round type="primary" size="small" @click="$router.replace('/mine/agent-apply')">去免费申请代理</van-button>
    </van-empty>

    <van-dialog v-model:show="chPop" title="新建推广渠道码" show-cancel-button confirm-button-text="创建" :before-close="createCh">
      <div style="padding:12px 16px">
        <van-field v-model="chForm.name" label="渠道名称" placeholder="如：新街口地推 / 门店前台" maxlength="40" style="background:var(--ios-fill);border-radius:10px;margin-bottom:8px" />
        <van-field v-model="chForm.scene" label="落地场景" placeholder="home / event / base / shop" maxlength="20" style="background:var(--ios-fill);border-radius:10px" />
      </div>
    </van-dialog>
  </div>
</template>
<script setup>
import { copyText } from '@/utils/clipboard'
import { onMounted, reactive, ref } from 'vue'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { del, get, post } from '@/api/request'
import { fmt } from '@/utils'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'

const user = useUserStore()
const d = ref(null), loaded = ref(false), tab = ref('ch'), chPop = ref(false)
const chForm = reactive({ name: '', scene: 'home' })

async function load() {
  try { d.value = (await get('/app/promo/agent/dashboard', null, { silent: true })).data }
  catch { d.value = null }
  finally { loaded.value = true }
}

async function createCh(action) {
  if (action !== 'confirm') return true
  if (!chForm.name.trim()) { showToast('请填写渠道名称'); return false }
  try {
    await post('/app/promo/channels', { name: chForm.name.trim(), scene: chForm.scene.trim() || 'home' })
    showSuccessToast('渠道已创建')
    chForm.name = ''
    load()
    return true
  } catch { return false }
}

async function delCh(ch) {
  try { await showConfirmDialog({ title: '删除渠道', message: `确定删除渠道「${ch.name}」吗？` }) } catch { return }
  await del('/app/promo/channels/' + ch.id)
  showSuccessToast('已删除'); load()
}

async function copyCh(ch) {
  if (!user.member?.inviteCode) { try { await user.load() } catch { /* ignore */ } }
  const code = user.member?.inviteCode || ''
  const url = `${location.origin}${location.pathname}#/promo?c=${code}&ch=${ch.code}&s=${ch.scene || 'home'}`
  await copyText(url, '渠道链接已复制')
}

async function reviewL2(ap, approve) {
  try { await showConfirmDialog({ title: approve ? '同意初审' : '拒绝申请', message: `确认${approve ? '同意' : '拒绝'}【${ap.realName}】加入您的区域推广团队？` }) } catch { return }
  await post(`/app/promo/agent/l2-review/${ap.id}`, { approve, remark: approve ? '一级代理同意' : '暂不招募' })
  showSuccessToast('已处理'); load()
}

async function toggleL2(s) {
  const enable = s.status !== 0
  try { await showConfirmDialog({ title: enable ? '启用代理' : '停用代理', message: `确认${enable ? '启用' : '停用'}【${s.nickname}】的二级代理身份？` }) } catch { return }
  await post(`/app/promo/agent/l2-toggle/${s.id}`, null, { params: { enable } })
  showSuccessToast('已更新'); load()
}

onMounted(() => {
  if (!user.member) user.load().catch(() => {})
  load()
})
</script>
<style scoped>
.hero { margin: 10px 16px 12px; border-radius: 18px; padding: 16px; color: #f5d9a8; background: linear-gradient(135deg,#1c1c1e,#3a3a3c); }
.ht { display: flex; align-items: center; gap: 8px; }
.badge { background: linear-gradient(120deg,#f5d9a8,#d4a35a); color: #2b1d07; font-size: 11px; font-weight: 700; padding: 2px 9px; border-radius: 99px; }
.reg { font-size: 14px; font-weight: 600; color: #fff; }
.hk { display: grid; grid-template-columns: repeat(4, 1fr); margin-top: 14px; text-align: center; }
.hk b { display: block; font-size: 20px; color: #fff; font-variant-numeric: tabular-nums; }
.hk span { font-size: 11px; opacity: .82; }
.hs { margin-top: 10px; padding-top: 8px; border-top: .5px solid rgba(255,255,255,.15); font-size: 12px; color: rgba(255,255,255,.85); }
.ccard { display: flex; flex-direction: column; gap: 8px; }
.ctop { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.cacts { display: flex; gap: 6px; flex-shrink: 0; }
.cfunnel { display: grid; grid-template-columns: repeat(3, 1fr); background: var(--ios-fill); border-radius: 8px; padding: 7px 0; text-align: center; font-size: 12px; color: var(--ios-text-2); }
.cfunnel b { color: var(--ios-text); font-size: 14px; }
.row { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 12px 16px; position: relative; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.rm { flex: 1; min-width: 0; }
.rn { font-size: 14px; font-weight: 600; margin-bottom: 2px; }
</style>
