<template>
  <div class="page no-tab">
    <NavBar><template #right><van-icon name="share-o" size="20" @click="share" /></template></NavBar>
    <template v-if="e">
      <img :src="e.cover" class="hero" />
      <div class="head">
        <div class="chips"><span class="chip" :class="EVENT_STATUS[e.status][1]">{{ EVENT_STATUS[e.status][0] }}</span><span class="chip blue">{{ dictLabel(dict, 'gd_event_type', e.eventType) }}</span></div>
        <h2>{{ e.name }}</h2>
      </div>
      <div v-if="e.currentRound" class="card card-pad live" @click="$router.push(`/event/${e.id}/live`)">
        <div><b>{{ e.status === 1 ? '比赛进行中 · 第 ' + e.currentRound + ' 轮' : '比赛已结束' }}</b><div class="caption">现场对阵、扫码录分与实时榜单</div></div>
        <van-button size="small" round type="primary" icon="bar-chart-o">{{ e.status === 1 ? '实时榜单' : '最终榜单' }}</van-button>
      </div>
      <div v-if="mine && teamMode" class="card card-pad team" :class="{ pend: mine.partnerStatus === 1 && mine.role === 'partner' }">
        <div class="tt"><van-icon name="friends" /> <b>{{ mine.teamName || '我的队伍' }}</b><span class="chip" :class="PS[mine.partnerStatus][1]">{{ PS[mine.partnerStatus][0] }}</span></div>
        <div class="caption">队长 {{ mine.leaderName }}<template v-if="mine.partnerId"> · 搭档 {{ mine.partnerName }}</template><template v-else> · 暂无搭档</template></div>
        <div v-if="e.status === 0" class="tops">
          <template v-if="mine.role === 'partner' && mine.partnerStatus === 1">
            <span class="caption">{{ mine.leaderName }} 邀请你作为搭档参赛</span>
            <van-button size="small" round plain @click="respond(false)">婉拒</van-button>
            <van-button size="small" round type="primary" @click="respond(true)">接受组队</van-button>
          </template>
          <van-button v-else-if="mine.role === 'partner' && mine.partnerStatus === 2" size="small" round plain @click="quitTeam">退出组队</van-button>
          <van-button v-else-if="mine.role === 'leader' && (!mine.partnerId || mine.partnerStatus === 3)" size="small" round type="primary" icon="plus" @click="pick.mode = 'invite'; openPick()">邀请牌友当搭档</van-button>
        </div>
      </div>
      <van-cell-group inset>
        <van-cell icon="clock-o" title="比赛时间" :value="fmt(e.startTime, 'M月D日 HH:mm') + ' - ' + fmt(e.endTime, 'HH:mm')" />
        <van-cell icon="underway-o" title="报名截止" :value="friendlyTime(e.signupEndTime)" />
        <van-cell icon="location-o" title="比赛基地" :value="e.baseName" is-link :to="'/base/' + e.baseId" />
        <van-cell icon="friends-o" title="报名人数" :value="e.signupCount + ' / ' + e.maxPlayers" />
        <van-cell icon="medal-o" title="冠军积分" :value="'+' + e.championPoints" />
      </van-cell-group>
      <div class="section-title">赛事介绍</div>
      <div class="card card-pad text">{{ e.intro || '暂无介绍' }}</div>
      <div class="section-title">赛事规则</div>
      <div class="card card-pad text">{{ e.rules || '按照中国掼蛋竞赛规则执行。' }}</div>
      <template v-if="scores.length">
        <div class="section-title">成绩积分</div>
        <div class="card">
          <div v-for="s in scores" :key="s.id" class="srow">
            <span class="rk" :class="'r' + s.ranking">{{ s.ranking }}</span>
            <span class="ellipsis nm">{{ s.memberName }}</span>
            <span class="footnote ellipsis">{{ s.remark }}</span>
            <b class="pt">+{{ s.points }}</b>
          </div>
        </div>
      </template>
      <p class="footnote tip">本赛事为纯竞技积分赛，成绩仅用于积分与段位评定。</p>
      <div class="bottom-bar">
        <template v-if="e.status === 0">
          <van-button v-if="mine?.role === 'partner'" round block disabled>{{ mine.partnerStatus === 1 ? '请在上方确认组队邀请' : '已作为搭档报名' }}</van-button>
          <van-button v-else-if="e.signed" round block plain @click="cancel">已报名 · 取消报名</van-button>
          <van-button v-else round block type="primary" :disabled="e.signupCount >= e.maxPlayers" @click="showSign = true">{{ e.signupCount >= e.maxPlayers ? '名额已满' : '立即报名' }}</van-button>
        </template>
        <van-button v-else round block disabled>{{ EVENT_STATUS[e.status][0] }}</van-button>
      </div>
    </template>
    <van-action-sheet v-model:show="showSign" title="赛事报名">
      <van-form @submit="signup">
        <van-cell-group inset style="margin-top:8px">
          <van-field v-model="form.phone" label="联系电话" type="tel" maxlength="11" placeholder="默认使用注册手机号" />
          <van-field v-if="teamMode" v-model="form.teamName" label="队伍名称" maxlength="20" placeholder="双人/团体赛请填写" />
          <van-field v-if="teamMode" :model-value="form.partner?.nickname || ''" label="搭档" readonly is-link placeholder="从互关牌友中选择（选填）" @click="pick.mode = 'signup'; openPick()" />
        </van-cell-group>
        <p v-if="teamMode" class="footnote" style="margin:8px 32px 0">选择搭档后，对方确认即组队成功；比赛积分两人各得一份。</p>
        <div style="padding:16px"><van-button round block type="primary" native-type="submit">确认报名</van-button></div>
      </van-form>
    </van-action-sheet>
    <van-action-sheet v-model:show="pick.show" title="选择搭档（互关牌友）">
      <div class="plist">
        <van-empty v-if="!pick.list.length" image-size="70" description="还没有互关牌友，先去关注常约的牌友吧" />
        <div v-for="f in pick.list" :key="f.id" class="prow" @click="choose(f)">
          <span class="ellipsis">{{ f.nickname }}</span><span class="caption">{{ RANKS[f.rankLevel] }}{{ f.games ? ' · 同局 ' + f.games + ' 次' : '' }}</span>
        </div>
      </div>
    </van-action-sheet>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import { fmt, friendlyTime, EVENT_STATUS, RANKS, useDict, dictLabel } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const route = useRoute(), router = useRouter()
const e = ref(null), scores = ref([]), showSign = ref(false)
const form = reactive({ phone: '', teamName: '', partner: null })
const mine = ref(null), teamMode = ref(false)
const PS = { 0: ['无搭档', 'gray'], 1: ['待确认', 'orange'], 2: ['已组队', 'green'], 3: ['搭档已婉拒', 'gray'] }
const pick = reactive({ show: false, list: [], mode: 'signup' })
async function openPick() { if (needLogin()) return; pick.list = (await get('/app/social/friends', { type: 'friends' })).data; pick.show = true }
async function choose(f) {
  pick.show = false
  if (pick.mode === 'signup') { form.partner = f; return }
  const r = await post(`/app/events/${e.value.id}/partner/invite?partnerId=${f.id}`); showSuccessToast(r.msg); load()
}
async function respond(accept) { const r = await post(`/app/events/${e.value.id}/partner?accept=${accept}`); showSuccessToast(r.msg); load() }
async function quitTeam() { await showConfirmDialog({ title: '退出组队', message: '退出后队长将以个人名义参赛，确定退出吗？' }); const r = await post(`/app/events/${e.value.id}/partner/quit`); showSuccessToast(r.msg); load() }
const dict = useDict('gd_event_type')
async function load() { const r = await get('/app/events/' + route.params.id); e.value = r.data.event; scores.value = r.data.scores; mine.value = r.data.mine; teamMode.value = r.data.teamMode }
function needLogin() { if (!getToken()) { router.push({ path: '/login', query: { redirect: route.fullPath } }); return true } }
async function signup() {
  if (needLogin()) return
  const r = await post(`/app/events/${e.value.id}/signup`, { phone: form.phone || null, teamName: form.teamName || null, partnerId: form.partner?.id || null })
  showSign.value = false; showSuccessToast(r.msg); load()
}
async function cancel() { await showConfirmDialog({ title: '取消报名', message: '确定取消该赛事报名吗？' }); await post(`/app/events/${e.value.id}/cancel`); showSuccessToast('已取消'); load() }
async function share() {
  const url = location.origin + location.pathname + '#/event/' + e.value.id
  if (navigator.share) { try { await navigator.share({ title: e.value.name, url }) } catch { /* cancel */ } return }
  try { await navigator.clipboard.writeText(e.value.name + ' ' + url) } catch { /* ignore */ }
  showToast('链接已复制')
}
onMounted(load)
</script>
<style scoped>
.team { border: 1.5px solid var(--ios-green); } .team.pend { border-color: #ff9500; }
.team .tt { display: flex; align-items: center; gap: 6px; margin-bottom: 4px; } .team .tt .chip { margin-left: auto; }
.tops { display: flex; align-items: center; justify-content: flex-end; gap: 8px; margin-top: 10px; flex-wrap: wrap; } .tops .caption { margin-right: auto; }
.plist { padding: 0 16px 20px; max-height: 50vh; overflow-y: auto; }
.prow { display: flex; justify-content: space-between; align-items: center; gap: 10px; padding: 14px 4px; border-bottom: .5px solid var(--ios-sep); }
.live { display: flex; align-items: center; justify-content: space-between; gap: 10px; border: 1.5px solid var(--ios-red); }
.hero { width: 100%; aspect-ratio: 16 / 8; object-fit: cover; display: block; }
.head { padding: 14px 20px 12px; } .head h2 { margin: 8px 0 0; font-size: 24px; }
.chips { display: flex; gap: 6px; }
.text { line-height: 1.65; white-space: pre-wrap; font-size: 15px; }
.srow { display: flex; align-items: center; gap: 10px; padding: 11px 16px; position: relative; }
.srow + .srow::before { content: ''; position: absolute; top: 0; left: 50px; right: 0; border-top: .5px solid var(--ios-sep); }
.rk { width: 24px; height: 24px; border-radius: 50%; font-size: 13px; font-weight: 600; display: flex; align-items: center; justify-content: center; background: var(--ios-fill); flex-shrink: 0; }
.rk.r1 { background: #ffd60a; color: #6b4e00; } .rk.r2 { background: #d1d1d6; color: #3a3a3c; } .rk.r3 { background: #d0a067; color: #fff; }
.nm { font-weight: 500; flex-shrink: 0; max-width: 40%; } .pt { margin-left: auto; color: var(--ios-red); flex-shrink: 0; }
.tip { margin: 4px 32px 80px; }
</style>
