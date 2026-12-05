<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="d">
      <div class="hero">
        <div class="who"><span class="av">{{ (t.memberName || '?').slice(0, 1) }}</span><div><b>{{ t.memberName }}</b><div class="cap">{{ d.mine ? '我发起的集赞' : '邀请你帮忙点个赞' }}</div></div></div>
        <h2>{{ d.activity?.name }}</h2>
        <div class="cap">集满 {{ t.target }} 个赞，免费获得「{{ d.activity?.couponName }}」</div>
        <div class="ring">
          <van-circle :current-rate="rate" :rate="rate" :stroke-width="80" size="140px" color="#fff" layer-color="rgba(255,255,255,.25)">
            <div class="rt"><b>{{ t.likedCount }}</b><span>/ {{ t.target }}</span></div>
          </van-circle>
        </div>
        <div class="status">
          <template v-if="t.status === 1">已集满解锁，优惠券已发放</template>
          <template v-else-if="t.status === 2">集赞已结束</template>
          <template v-else>还差 {{ t.target - t.likedCount }} 个赞 · {{ fmt(t.expireTime, 'M月D日 HH:mm') }} 截止</template>
        </div>
      </div>
      <div class="acts">
        <template v-if="d.mine">
          <van-button v-if="t.status === 0" round block type="primary" icon="share-o" @click="share">分享给牌友</van-button>
          <van-button v-else-if="t.status === 1" round block type="primary" @click="$router.push('/mine/coupons')">去“我的优惠券”查看</van-button>
          <van-button v-else round block type="primary" @click="$router.push('/activity/' + t.activityId)">重新发起</van-button>
        </template>
        <template v-else>
          <van-button v-if="d.liked" round block disabled icon="good-job">已为 TA 点赞</van-button>
          <van-button v-else-if="t.status === 0" round block type="primary" icon="good-job-o" :loading="liking" @click="like">帮 TA 点赞</van-button>
          <van-button v-else round block disabled>{{ t.status === 1 ? 'TA 已集满' : '集赞已结束' }}</van-button>
          <van-button round block plain type="primary" style="margin-top:10px" @click="$router.push('/activity/' + t.activityId)">我也要免费领</van-button>
        </template>
      </div>
      <div class="section-title">点赞好友 <span class="footnote">{{ t.likers?.length || 0 }} 人</span></div>
      <div class="card">
        <div v-for="x in t.likers" :key="x.memberId" class="lk">
          <span class="av sm">{{ (x.nickname || '?').slice(0, 1) }}</span>
          <div class="main"><b>{{ x.nickname }}</b><div class="footnote">{{ fmt(x.time, 'M月D日 HH:mm') }}</div></div>
          <van-icon name="good-job" color="#ff3b30" />
        </div>
        <van-empty v-if="!t.likers?.length" description="还没有人点赞，快去分享吧" />
      </div>
      <p class="footnote" style="text-align:center;margin:8px 32px">每位好友对同一集赞只能点 1 次赞。</p>
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { fmt } from '@/utils'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'
const route = useRoute(), router = useRouter()
const d = ref(null), liking = ref(false)
const t = computed(() => d.value.task)
const rate = computed(() => Math.min(100, Math.round((t.value.likedCount / t.value.target) * 100)))
async function load() { d.value = (await get('/app/activity/like/' + route.params.taskId)).data }
async function like() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  liking.value = true
  try { const r = await post('/app/activity/like/' + t.value.id); showSuccessToast(r.msg); load() } finally { liking.value = false }
}
async function share() {
  const url = location.href
  try { if (navigator.share) await navigator.share({ title: d.value.activity?.name, url }); else { await navigator.clipboard.writeText(url); showToast('链接已复制，发给牌友吧') } } catch { showToast('请复制浏览器地址分享') }
}
onMounted(load)
</script>
<style scoped>
.hero { padding: 20px; color: #fff; background: linear-gradient(135deg, #ff9500, #ff2d55); text-align: center; }
.who { display: flex; align-items: center; gap: 10px; text-align: left; }
.av { width: 40px; height: 40px; border-radius: 50%; background: rgba(255,255,255,.3); color: #fff; font-weight: 700; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.av.sm { width: 32px; height: 32px; background: var(--ios-red); font-size: 14px; }
.hero h2 { margin: 14px 0 4px; font-size: 22px; } .cap { font-size: 13px; opacity: .9; }
.ring { margin: 18px auto 10px; width: 140px; }
.rt { position: absolute; inset: 0; display: flex; align-items: baseline; justify-content: center; padding-top: 48px; gap: 2px; }
.rt b { font-size: 36px; } .rt span { font-size: 15px; opacity: .85; }
.status { font-size: 14px; font-weight: 600; }
.acts { padding: 16px; }
.lk { display: flex; align-items: center; gap: 12px; padding: 10px 16px; position: relative; }
.lk + .lk::before { content: ''; position: absolute; top: 0; left: 60px; right: 0; border-top: .5px solid var(--ios-sep); }
.main { flex: 1; min-width: 0; }
</style>
