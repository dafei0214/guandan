<template>
  <div class="page no-tab">
    <NavBar :title="d?.self ? '我的主页' : '牌友主页'" />
    <template v-if="d">
      <div class="hero card">
        <div class="av" :style="{ background: RANK_COLORS[d.member.rankLevel] || '#8e8e93' }">
          <img v-if="d.member.avatar" :src="d.member.avatar" /><span v-else>{{ d.member.nickname?.slice(0, 1) }}</span>
        </div>
        <div class="nm">{{ d.member.nickname }}</div>
        <div class="caption">
          <template v-if="!d.recordsHidden">{{ RANKS[d.member.rankLevel] }} · {{ d.member.points }} 积分</template>
          <template v-else>段位积分已隐藏</template>
          · {{ d.basicHidden ? '城市已隐藏' : (d.member.city || '—') }}
        </div>
        <div class="fl">
          <span><b>{{ d.following }}</b> 关注</span><span><b>{{ d.followers }}</b> 粉丝</span>
          <span v-if="!d.recordsHidden"><b :class="{ low: d.member.creditScore < 80 }">{{ d.member.creditScore }}</b> 信用分</span>
        </div>
        <div v-if="!d.self" class="ops">
          <van-button round size="small" :type="d.isFollowing ? 'default' : 'primary'" :plain="d.isFollowing" :icon="d.isFollowing ? 'success' : 'plus'" @click="toggle">
            {{ d.isFollowing ? (d.followsMe ? '互相关注' : '已关注') : (d.followsMe ? '回关' : '关注') }}
          </van-button>
          <van-button round size="small" plain type="primary" color="#c81e1e" icon="friends-o" @click="addFriend">加好友</van-button>
          <van-button round size="small" type="primary" color="#2563eb" icon="chat-o" @click="sendDm">私信</van-button>
        </div>
        <div v-if="!d.self && d.gamesTogether" class="caption" style="margin-top:6px">一起打过 {{ d.gamesTogether }} 局</div>
        <div v-else class="ops"><van-button round size="small" plain type="primary" icon="friends-o" @click="$router.push('/mine/friends')">我的牌友</van-button></div>
      </div>

      <div class="section-title">约局战绩</div>
      <div v-if="d.recordsHidden || !d.record" class="card card-pad caption" style="text-align:center;padding:22px 16px">
        <van-icon name="eye-o" /> 对方已设置隐藏段位与战绩
      </div>
      <div v-else class="card stats">
        <div><b>{{ d.record.games }}</b><span>参与局数</span></div>
        <div><b>{{ d.record.wins }}<small>胜</small>{{ d.record.loses }}<small>负</small>{{ d.record.draws }}<small>平</small></b><span>登记战绩</span></div>
        <div><b>{{ d.record.winRate == null ? '—' : d.record.winRate + '%' }}</b><span>胜率</span></div>
        <div><b>{{ d.record.attendRate == null ? '—' : d.record.attendRate + '%' }}</b><span>到场率</span></div>
      </div>

      <div class="section-title">牌友评价 <span class="caption">共 {{ d.reviews.count }} 条</span></div>
      <div class="card card-pad">
        <template v-if="d.reviews.count">
          <div v-for="k in DIMS" :key="k[0]" class="dim">
            <span class="dl">{{ k[1] }}</span><van-rate :model-value="d.reviews[k[0]]" readonly allow-half size="16" color="#ff9500" void-color="#e5e5ea" /><b>{{ d.reviews[k[0]] }}</b>
          </div>
          <div class="tags">
            <span v-for="t in d.reviews.tags" :key="t.tag" class="tg" :class="{ neg: NEG.includes(t.tag) }">{{ t.tag }} <i>{{ t.count }}</i></span>
          </div>
        </template>
        <van-empty v-else image-size="70" description="还没有收到评价" />
      </div>
      <div v-if="d.reviews.recent.length" class="card">
        <div v-for="(r, i) in d.reviews.recent" :key="i" class="rv">
          <div class="rh"><span class="caption">匿名牌友</span><van-rate :model-value="r.star" readonly size="12" color="#ff9500" void-color="#e5e5ea" /><span class="footnote rt">{{ fmt(r.time, 'MM-DD') }}</span></div>
          <div>{{ r.content }}</div>
        </div>
      </div>
      <p class="footnote" style="text-align:center;margin:10px 24px 24px">评价来自一起打过牌的牌友，匿名展示；违规评价会被平台隐藏。</p>
    </template>
  </div>
</template>
<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { get, post } from '@/api/request'
import { fmt, RANKS, RANK_COLORS } from '@/utils'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'
const route = useRoute(), router = useRouter()
const d = ref(null)
const DIMS = [['punctual', '守时'], ['manner', '牌品'], ['skill', '牌技']]
const NEG = ['迟到', '催牌', '情绪激动', '中途离场']
async function load() { d.value = (await get('/app/social/member/' + route.params.id)).data }
async function toggle() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  const r = await post(`/app/social/follow/${d.value.member.id}?on=${!d.value.isFollowing}`)
  showToast(r.msg); load()
}
async function addFriend() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  await post('/app/im/friends/apply', { toMemberId: d.value.member.id, helloMsg: '在牌友主页看到你，想加个好友约牌！', source: 'profile' })
  showToast('好友申请已发送')
}
async function sendDm() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  const r = await post(`/app/im/convs/direct/${d.value.member.id}`)
  router.push('/chat/room/' + r.data.id)
}
watch(() => route.params.id, v => v && load())
onMounted(load)
</script>
<style scoped>
.hero { margin: 12px 16px; padding: 20px 16px 16px; text-align: center; }
.av { width: 72px; height: 72px; border-radius: 50%; margin: 0 auto 8px; color: #fff; font-size: 28px; font-weight: 600; display: flex; align-items: center; justify-content: center; overflow: hidden; }
.av img { width: 100%; height: 100%; object-fit: cover; }
.nm { font-size: 20px; font-weight: 700; margin-bottom: 2px; }
.fl { display: flex; justify-content: center; gap: 22px; margin: 12px 0 4px; font-size: 13px; color: var(--ios-text-2); }
.fl b { font-size: 17px; color: var(--ios-text); margin-right: 2px; } .fl b.low { color: var(--ios-red); }
.ops { display: flex; justify-content: center; align-items: center; gap: 10px; margin-top: 10px; }
.stats { display: grid; grid-template-columns: repeat(4, 1fr); padding: 14px 6px; text-align: center; }
.stats b { display: block; font-size: 18px; } .stats small { font-size: 11px; font-weight: 400; color: var(--ios-text-2); margin: 0 1px; }
.stats span { font-size: 12px; color: var(--ios-text-2); }
.dim { display: flex; align-items: center; gap: 10px; padding: 4px 0; } .dl { width: 36px; color: var(--ios-text-2); font-size: 14px; } .dim b { margin-left: auto; color: #ff9500; }
.tags { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 10px; }
.tg { padding: 4px 10px; border-radius: 12px; background: rgba(52,199,89,.12); color: var(--ios-green); font-size: 13px; }
.tg.neg { background: rgba(255,59,48,.1); color: var(--ios-red); } .tg i { font-style: normal; opacity: .7; margin-left: 2px; }
.rv { padding: 12px 16px; position: relative; } .rv + .rv::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.rh { display: flex; align-items: center; gap: 8px; margin-bottom: 4px; } .rt { margin-left: auto; }
</style>
