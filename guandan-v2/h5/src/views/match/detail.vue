<template>
  <div class="page no-tab">
    <NavBar><template #right><van-icon name="share-o" size="20" @click="share" /></template></NavBar>
    <template v-if="m">
      <div class="head">
        <span class="chip" :class="MATCH_STATUS[m.status][1]">{{ MATCH_STATUS[m.status][0] }}</span>
        <h2>{{ m.title }}</h2>
        <div class="caption">由 {{ m.creatorName }} 发起</div>
      </div>
      <van-cell-group inset>
        <van-cell icon="clock-o" title="开局时间" :value="friendlyTime(m.startTime)" />
        <van-cell icon="hourglass-o" title="预计时长" :value="m.duration + ' 小时'" />
        <van-cell icon="location-o" title="地点" :value="m.baseName" is-link :to="'/base/' + m.baseId" />
        <van-cell icon="medal-o" title="段位要求" :value="m.levelLimit ? RANKS[m.levelLimit] + '及以上' : '不限'" />
      </van-cell-group>
      <div class="section-title">已报名 {{ m.joinedCount }}/{{ m.maxPlayers }}</div>
      <div class="card card-pad seats">
        <div v-for="i in m.maxPlayers" :key="i" class="seat">
          <template v-if="m.players[i - 1]">
            <div class="av" @click="$router.push('/member/' + m.players[i - 1].id)" :style="{ background: RANK_COLORS[m.players[i - 1].rankLevel] }">{{ m.players[i - 1].nickname.slice(0, 1) }}</div>
            <div class="nm ellipsis">{{ m.players[i - 1].nickname }}</div>
            <div class="footnote">{{ RANKS[m.players[i - 1].rankLevel] }}</div>
            <div class="cr" :class="{ low: (m.players[i - 1].creditScore ?? 100) < 80 }">信用 {{ m.players[i - 1].creditScore ?? 100 }}</div>
            <span v-if="m.attendance && m.attendance[m.players[i - 1].id] === 2" class="ns">未到场</span>
            <span v-else-if="m.results && m.results[m.players[i - 1].id]" class="rb" :class="'r' + m.results[m.players[i - 1].id]">{{ RES[m.results[m.players[i - 1].id]] }}</span>
          </template>
          <template v-else><div class="av empty"><van-icon name="plus" /></div><div class="nm footnote">虚位以待</div></template>
        </div>
      </div>
      <div v-if="m.description" class="card card-pad"><div class="caption" style="margin-bottom:4px">约局说明</div>{{ m.description }}</div>
      <div v-if="m.booking" class="card card-pad lock" @click="$router.push('/mine/bookings')">
        <van-icon name="passed" /> <span>已锁桌：<b>{{ m.booking.tableName }}</b> · {{ m.booking.bookDate }} {{ m.booking.slot }}，到店出示核销码签到</span>
      </div>
      <div v-else-if="isCreator && m.status === 1" class="card card-pad lock-cta">
        <div><b>人齐了，一键锁桌</b><div class="caption">自动为开局时段锁定 {{ m.baseName }} 的空闲牌桌，并通知全部搭子</div></div>
        <van-button size="small" round type="primary" :loading="locking" @click="lockTable">一键锁桌</van-button>
      </div>
      <template v-if="canMark">
        <div class="section-title">到场确认 <span class="caption">开局后 48 小时内可标记</span></div>
        <div class="card">
          <div v-for="p in m.players.filter(x => x.id !== m.creatorId)" :key="p.id" class="att">
            <span class="ellipsis">{{ p.nickname }}</span>
            <div class="seg">
              <span :class="{ on: m.attendance[p.id] === 1 }" @click="mark(p, 1)">已到场</span>
              <span :class="{ on: m.attendance[p.id] === 2, bad: true }" @click="mark(p, 2)">未到场</span>
            </div>
          </div>
        </div>
        <p class="footnote" style="margin:4px 32px 10px">标记“未到场”将扣减对方信用分，对方可申诉；请如实标记。</p>
      </template>
      <div v-if="m.joined && m.status === 0" class="card card-pad lock-cta invite-cta">
        <div><b>邀请牌友来凑局</b><div class="caption">从互关牌友、常约牌友中一键邀请，还差 {{ m.maxPlayers - m.joinedCount }} 人</div></div>
        <van-button size="small" round type="primary" @click="openInvite">邀请牌友</van-button>
      </div>
      <template v-if="started && m.joined">
        <div v-if="canRecord" class="card card-pad lock-cta rec-cta">
          <div><b>登记本局战绩</b><div class="caption">胜 +{{ rules.win }} 分、平 +{{ rules.draw }} 分，计入积分与段位；只能登记一次</div></div>
          <van-button size="small" round type="primary" @click="openRecord">登记战绩</van-button>
        </div>
        <template v-if="reviewTargets.length && inReviewWindow">
          <div class="section-title">评价牌友 <span class="caption">开局后 {{ rules.reviewDays }} 天内，评价会展示在对方主页</span></div>
          <div class="card">
            <div v-for="p in reviewTargets" :key="p.id" class="att">
              <span class="ellipsis pl" @click="$router.push('/member/' + p.id)"><span class="mini" :style="{ background: RANK_COLORS[p.rankLevel] }">{{ p.nickname.slice(0, 1) }}</span>{{ p.nickname }}</span>
              <van-button v-if="m.reviewed?.includes(p.id)" size="small" round disabled>已评价</van-button>
              <van-button v-else size="small" round plain type="primary" @click="openReview(p)">评价</van-button>
            </div>
          </div>
        </template>
      </template>
      <div v-if="m.status === 1" class="card card-pad full-tip"><van-icon name="passed" /> 已满员！所有参与者已收到开局通知，请按时到达 {{ m.baseName }}。</div>
      <div v-if="m.status === 0 && !m.joined && !isCreator" class="card sub-cell">
        <van-cell center title="满员时微信通知我" label="授权订阅消息，人满后第一时间提醒">
          <template #right-icon><van-switch v-model="subscribe" :active-value="1" :inactive-value="0" size="22" /></template>
        </van-cell>
      </div>
      <p class="footnote" style="margin:0 32px">满员后系统将发送站内消息，并向已授权订阅消息的参与者推送微信通知。</p>
      <div class="bottom-bar">
        <van-button icon="share-o" round plain type="primary" @click="share">邀请好友</van-button>
        <template v-if="m.status === 0 || m.status === 1">
          <van-button v-if="isCreator" round block type="danger" plain @click="cancel">取消约局</van-button>
          <van-button v-else-if="m.joined" round block plain @click="quit">退出约局</van-button>
          <van-button v-else round block type="primary" :disabled="m.status !== 0" @click="join">{{ m.status === 0 ? '立即报名' : '已满员' }}</van-button>
        </template>
        <van-button v-else round block disabled>{{ MATCH_STATUS[m.status][0] }}</van-button>
      </div>
    </template>
    <van-popup v-model:show="rec.show" position="bottom" round closeable>
      <div class="pop">
        <div class="pt">登记本局战绩</div>
        <p class="caption">请按实际对局结果登记，未到场的成员不计战绩。</p>
        <div v-for="p in recPlayers" :key="p.id" class="att">
          <span class="ellipsis">{{ p.nickname }}</span>
          <div class="seg">
            <span :class="{ on: rec.v[p.id] === 1 }" @click="rec.v[p.id] = 1">胜</span>
            <span :class="{ on: rec.v[p.id] === 3, mid: true }" @click="rec.v[p.id] = 3">平</span>
            <span :class="{ on: rec.v[p.id] === 2, bad: true }" @click="rec.v[p.id] = 2">负</span>
          </div>
        </div>
        <van-button round block type="primary" style="margin-top:14px" :loading="rec.saving" @click="saveRecord">提交战绩</van-button>
      </div>
    </van-popup>
    <van-popup v-model:show="rv.show" position="bottom" round closeable>
      <div v-if="rv.p" class="pop">
        <div class="pt">评价 {{ rv.p.nickname }}</div>
        <div class="rate"><span>守时</span><van-rate v-model="rv.punctual" color="#ff9500" /></div>
        <div class="rate"><span>牌品</span><van-rate v-model="rv.manner" color="#ff9500" /></div>
        <div class="rate"><span>牌技</span><van-rate v-model="rv.skill" color="#ff9500" /></div>
        <div class="tagbox">
          <span v-for="t in dict.gd_review_tag || []" :key="t.text" class="tg" :class="{ on: rv.tags.includes(t.text), neg: NEG.includes(t.text) }" @click="toggleTag(t.text)">{{ t.text }}</span>
        </div>
        <van-field v-model="rv.content" type="textarea" rows="2" maxlength="100" show-word-limit placeholder="说说这局的感受（选填）" class="ta" />
        <van-button round block type="primary" style="margin-top:12px" :loading="rv.saving" @click="saveReview">提交评价</van-button>
      </div>
    </van-popup>
    <van-popup v-model:show="inv.show" position="bottom" round closeable :style="{ maxHeight: '75%' }">
      <div class="pop">
        <div class="pt">邀请牌友</div>
        <van-empty v-if="!inv.list.length" image-size="80" description="还没有牌友，去约几局或关注常约的人吧" />
        <van-checkbox-group v-model="inv.sel">
          <div v-for="f in inv.list" :key="f.id" class="att">
            <span class="ellipsis pl"><span class="mini" :style="{ background: RANK_COLORS[f.rankLevel] }">{{ f.nickname.slice(0, 1) }}</span>{{ f.nickname }}
              <small class="caption">{{ f.isFollowing && f.followsMe ? '互关' : f.isFollowing ? '已关注' : '' }}{{ f.games ? ' · 同局 ' + f.games + ' 次' : '' }}</small></span>
            <span v-if="f.joined" class="caption">已在局中</span>
            <span v-else-if="f.invited" class="caption">已邀请</span>
            <van-checkbox v-else :name="f.id" checked-color="#ff3b30" />
          </div>
        </van-checkbox-group>
        <van-button v-if="inv.list.length" round block type="primary" style="margin-top:14px" :disabled="!inv.sel.length" @click="sendInvite">发送邀请{{ inv.sel.length ? '（' + inv.sel.length + '）' : '' }}</van-button>
      </div>
    </van-popup>
    <van-share-sheet v-model:show="showShare" title="分享给微信好友" :options="shareOpts" @select="onShare" />
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { useRoute } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { friendlyTime, MATCH_STATUS, RANKS, RANK_COLORS, useDict } from '@/utils'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'
const route = useRoute(), user = useUserStore()
const m = ref(null), showShare = ref(false), subscribe = ref(1)
const shareOpts = [{ name: '微信好友', icon: 'wechat' }, { name: '复制链接', icon: 'link' }, { name: '系统分享', icon: 'share' }]
const isCreator = computed(() => user.member && m.value && user.member.id === m.value.creatorId)
const canMark = computed(() => isCreator.value && m.value.status !== 3 && dayjs().isAfter(dayjs(m.value.startTime)) && dayjs().isBefore(dayjs(m.value.startTime).add(48, 'hour')) && m.value.players.length > 1)
const locking = ref(false)
const RES = { 1: '胜', 2: '负', 3: '平' }
const NEG = ['迟到', '催牌', '情绪激动', '中途离场']
const dict = useDict('gd_review_tag')
const rules = ref({ win: 3, draw: 1, recordHours: 48, reviewDays: 7 })
const started = computed(() => m.value && m.value.status !== 3 && dayjs().isAfter(dayjs(m.value.startTime)))
const recorded = computed(() => m.value && Object.values(m.value.results || {}).some(v => v > 0))
const canRecord = computed(() => isCreator.value && started.value && !recorded.value && dayjs().isBefore(dayjs(m.value.startTime).add(rules.value.recordHours, 'hour')) && m.value.players.length > 1)
const inReviewWindow = computed(() => started.value && dayjs().isBefore(dayjs(m.value.startTime).add(rules.value.reviewDays, 'day')) && m.value.attendance?.[user.member?.id] !== 2)
const reviewTargets = computed(() => (m.value?.players || []).filter(p => p.id !== user.member?.id))
const recPlayers = computed(() => (m.value?.players || []).filter(p => m.value.attendance?.[p.id] !== 2))
const rec = reactive({ show: false, v: {}, saving: false })
function openRecord() { rec.v = {}; rec.show = true }
async function saveRecord() {
  const results = recPlayers.value.map(p => ({ memberId: p.id, result: rec.v[p.id] }))
  if (results.some(r => !r.result)) return showToast('请为每位到场成员选择胜、平或负')
  rec.saving = true
  try { const r = await post(`/app/match/${m.value.id}/results`, { results }); showSuccessToast(r.msg); rec.show = false; load() } finally { rec.saving = false }
}
const rv = reactive({ show: false, p: null, punctual: 5, manner: 5, skill: 4, tags: [], content: '', saving: false })
function openReview(p) { Object.assign(rv, { show: true, p, punctual: 5, manner: 5, skill: 4, tags: [], content: '' }) }
function toggleTag(t) { const i = rv.tags.indexOf(t); if (i >= 0) rv.tags.splice(i, 1); else if (rv.tags.length < 5) rv.tags.push(t); else showToast('最多选 5 个标签') }
async function saveReview() {
  rv.saving = true
  try {
    const r = await post(`/app/match/${m.value.id}/review`, { targetId: rv.p.id, punctual: rv.punctual, manner: rv.manner, skill: rv.skill, tags: rv.tags, content: rv.content })
    showSuccessToast(r.msg); rv.show = false; load()
  } finally { rv.saving = false }
}
const inv = reactive({ show: false, list: [], sel: [] })
async function openInvite() { inv.sel = []; inv.list = (await get(`/app/match/${m.value.id}/invitable`)).data; inv.show = true }
async function sendInvite() { const r = await post(`/app/match/${m.value.id}/invite`, { memberIds: inv.sel }); showSuccessToast(r.msg); inv.show = false }
async function lockTable() {
  await showConfirmDialog({ title: '一键锁桌', message: `为 ${friendlyTime(m.value.startTime)} 在 ${m.value.baseName} 锁定一张空闲牌桌？` })
  locking.value = true
  try { const r = await post(`/app/match/${m.value.id}/lockTable`); showSuccessToast({ message: r.msg, wordBreak: 'break-word' }); load() } finally { locking.value = false }
}
async function mark(p, attend) {
  if (m.value.attendance[p.id] === attend) return
  if (attend === 2) await showConfirmDialog({ title: '标记未到场', message: `确认 ${p.nickname} 未到场？将扣减其信用分。` })
  const r = await post(`/app/match/${m.value.id}/attend`, { memberId: p.id, attend }); showToast(r.msg); load()
}
async function load() { m.value = (await get('/app/match/' + route.params.id)).data; if (!user.member) user.load() }
async function join() { const r = await post(`/app/match/${m.value.id}/join?subscribe=${subscribe.value}`); showSuccessToast({ message: r.msg, wordBreak: "break-word" }); load() }
async function quit() { await showConfirmDialog({ title: '退出约局', message: '确定退出该约局吗？' }); await post(`/app/match/${m.value.id}/quit`); showSuccessToast('已退出'); load() }
async function cancel() { await showConfirmDialog({ title: '取消约局', message: '取消后将通知所有已报名的搭子' }); await post(`/app/match/${m.value.id}/cancel`); showSuccessToast('已取消'); load() }
const link = () => location.origin + location.pathname + '#/match/' + m.value.id
function share() { showShare.value = true }
async function onShare(o) {
  const text = `【掼蛋约局】${m.value.title}｜${friendlyTime(m.value.startTime)}｜${m.value.baseName}｜还差${m.value.maxPlayers - m.value.joinedCount}人`
  if (o.name === '系统分享' && navigator.share) { try { await navigator.share({ title: m.value.title, text, url: link() }) } catch { /* cancel */ } }
  else {
    try { await navigator.clipboard.writeText(text + ' ' + link()) } catch { /* ignore */ }
    showToast(o.name === '微信好友' ? '链接已复制，打开微信粘贴发送给好友（小程序版可直接转发）' : '链接已复制')
  }
  showShare.value = false
}
onMounted(async () => { load(); try { rules.value = (await get('/app/social/rules', null, { silent: true })).data } catch { /* 默认值 */ } })
</script>
<style scoped>
.seat { position: relative; }
.cr { font-size: 11px; color: var(--ios-green); } .cr.low { color: var(--ios-red); }
.ns { position: absolute; top: -4px; right: 0; font-size: 10px; background: var(--ios-red); color: #fff; border-radius: 6px; padding: 0 4px; }
.lock { color: var(--ios-green); display: flex; gap: 6px; align-items: center; font-size: 14px; }
.lock-cta { display: flex; justify-content: space-between; align-items: center; gap: 10px; border: 1.5px solid var(--ios-green); }
.att { display: flex; align-items: center; justify-content: space-between; padding: 10px 16px; position: relative; gap: 10px; }
.att + .att::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.seg { display: flex; background: var(--ios-fill); border-radius: 8px; padding: 2px; flex-shrink: 0; }
.seg span { padding: 4px 10px; font-size: 13px; border-radius: 6px; color: var(--ios-text-2); }
.seg span.on { background: var(--ios-card); color: var(--ios-green); font-weight: 600; box-shadow: 0 1px 3px rgba(0,0,0,.1); }
.seg span.on.bad { color: var(--ios-red); }
.rb { position: absolute; top: -4px; right: 2px; font-size: 10px; color: #fff; border-radius: 6px; padding: 0 5px; }
.rb.r1 { background: var(--ios-green); } .rb.r2 { background: var(--ios-text-3); } .rb.r3 { background: #ff9500; }
.lock-cta .van-button { flex-shrink: 0; white-space: nowrap; }
.invite-cta { border-color: var(--ios-red); } .rec-cta { border-color: #ff9500; }
.pl { display: flex; align-items: center; gap: 8px; min-width: 0; flex: 1; } .pl small { margin-left: 4px; }
.mini { width: 28px; height: 28px; border-radius: 50%; color: #fff; font-size: 13px; display: inline-flex; align-items: center; justify-content: center; flex-shrink: 0; }
.seg span.on.mid { color: #ff9500; }
.pop { padding: 20px 16px calc(16px + env(safe-area-inset-bottom)); } .pop .att { padding: 10px 0; } .pop .att + .att::before { left: 0; }
.pt { font-size: 18px; font-weight: 600; margin-bottom: 6px; }
.rate { display: flex; align-items: center; gap: 14px; padding: 8px 0; } .rate span { width: 36px; color: var(--ios-text-2); }
.tagbox { display: flex; flex-wrap: wrap; gap: 8px; margin: 10px 0; }
.tg { padding: 5px 12px; border-radius: 14px; background: var(--ios-fill); font-size: 13px; }
.tg.on { background: rgba(52,199,89,.15); color: var(--ios-green); } .tg.on.neg { background: rgba(255,59,48,.12); color: var(--ios-red); }
.ta { background: var(--ios-fill); border-radius: 10px; }
.full-tip { color: #34c759; font-weight: 600; display: flex; gap: 6px; align-items: center; }
.sub-cell { overflow: hidden; padding: 0; }
.head { padding: 16px 20px 14px; } .head h2 { margin: 8px 0 4px; font-size: 24px; }
.seats { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px 6px; }
.seat { text-align: center; min-width: 0; }
.av { width: 52px; height: 52px; border-radius: 50%; margin: 0 auto 6px; color: #fff; font-size: 20px; font-weight: 600; display: flex; align-items: center; justify-content: center; }
.av.empty { background: var(--ios-fill); color: var(--ios-text-3); border: 1.5px dashed var(--ios-text-3); }
.nm { font-size: 13px; }
.bottom-bar .van-button:first-child { flex-shrink: 0; }
</style>
