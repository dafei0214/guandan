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
            <div class="av" :style="{ background: RANK_COLORS[m.players[i - 1].rankLevel] }">{{ m.players[i - 1].nickname.slice(0, 1) }}</div>
            <div class="nm ellipsis">{{ m.players[i - 1].nickname }}</div>
            <div class="footnote">{{ RANKS[m.players[i - 1].rankLevel] }}</div>
          </template>
          <template v-else><div class="av empty"><van-icon name="plus" /></div><div class="nm footnote">虚位以待</div></template>
        </div>
      </div>
      <div v-if="m.description" class="card card-pad"><div class="caption" style="margin-bottom:4px">约局说明</div>{{ m.description }}</div>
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
    <van-share-sheet v-model:show="showShare" title="分享给微信好友" :options="shareOpts" @select="onShare" />
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { friendlyTime, MATCH_STATUS, RANKS, RANK_COLORS } from '@/utils'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'
const route = useRoute(), user = useUserStore()
const m = ref(null), showShare = ref(false), subscribe = ref(1)
const shareOpts = [{ name: '微信好友', icon: 'wechat' }, { name: '复制链接', icon: 'link' }, { name: '系统分享', icon: 'share' }]
const isCreator = computed(() => user.member && m.value && user.member.id === m.value.creatorId)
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
onMounted(load)
</script>
<style scoped>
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
