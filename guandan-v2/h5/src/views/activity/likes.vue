<template>
  <div class="page no-tab">
    <NavBar title="集赞领券" />
    <div class="hero">
      <div class="ht">好友点赞 · 解锁免费券</div>
      <div class="hs">发起集赞后把助力码或链接分享给牌友，集满目标赞数自动发券到「我的优惠券」，可用于约局、赛事报名和商家套餐。</div>
    </div>

    <div class="card card-pad boost-box">
      <div class="caption" style="margin-bottom:8px">帮好友点赞助力（输入牌友分享的助力码，如 LK000001）</div>
      <div class="binp">
        <van-field v-model="friendCode" maxlength="10" placeholder="输入助力码" class="bf" />
        <van-button round type="primary" size="small" :disabled="!friendCode.trim()" :loading="boosting === 'input'" @click="boost(friendCode)">点赞助力</van-button>
      </div>
    </div>

    <div class="section-title">可开启的集赞活动</div>
    <div v-for="t in templates" :key="t.id" class="card card-pad tpl" @click="$router.push('/activity/' + t.id)">
      <div class="tpl-val">
        <b>{{ t.likeTarget || 3 }}</b>
        <span>个赞解锁</span>
      </div>
      <div class="tpl-info">
        <div class="tname">{{ t.name }}</div>
        <div class="chips">
          <span class="chip orange">集满 {{ t.likeTarget || 3 }} 赞</span>
          <span v-if="t.couponName" class="chip blue">{{ t.couponName }}</span>
        </div>
        <div class="footnote">{{ t.endTime ? fmt(t.endTime, 'M月D日') + ' 截止' : '长期有效' }}<template v-if="t.remainStock != null"> · 剩余 {{ t.remainStock }} 张</template></div>
      </div>
      <van-button round size="small" type="primary" :loading="starting === t.id" @click.stop="startTask(t)">发起集赞</van-button>
    </div>
    <van-empty v-if="loaded && !templates.length" image-size="64" description="暂无进行中的集赞领券活动" />

    <div class="section-title">我的集赞任务 <span class="more" @click="$router.push('/mine/coupons')">查看已领券</span></div>
    <div v-if="!loggedIn" class="card card-pad" style="text-align:center">
      <div class="caption" style="margin-bottom:10px">登录后查看与管理你的集赞助力任务</div>
      <van-button round size="small" type="primary" @click="$router.push({ path: '/login', query: { redirect: $route.fullPath } })">去登录</van-button>
    </div>
    <template v-else>
      <div v-for="tk in myTasks" :key="tk.id" class="card card-pad task" @click="$router.push('/like/' + tk.id)">
        <div class="ttop">
          <b>{{ tk.activityName }}</b>
          <span class="chip" :class="tk.status === 1 ? 'green' : tk.status === 2 ? 'gray' : 'orange'">{{ tk.status === 1 ? '已解锁发券' : tk.status === 2 ? '已结束' : `进行中 ${tk.likedCount}/${tk.target}` }}</span>
        </div>
        <div class="prog-wrap">
          <van-progress :percentage="Math.min(100, Math.round((tk.likedCount * 100) / Math.max(1, tk.target)))" :color="tk.status === 1 ? '#34c759' : '#ff3b30'" stroke-width="8" />
        </div>
        <div class="tmeta">
          <span>助力码：<b class="scode">{{ tk.shareCode }}</b></span>
          <span class="footnote">{{ fmt(tk.expireTime, 'M月D日 HH:mm') }} 截止</span>
        </div>
        <div v-if="tk.status === 0" class="tact">
          <van-button size="small" round plain icon="share-o" @click.stop="copyCode(tk)">复制助力码</van-button>
          <van-button size="small" round type="primary" @click.stop="$router.push('/like/' + tk.id)">查看进度</van-button>
        </div>
      </div>
      <van-empty v-if="loaded && !myTasks.length" image-size="64" description="还没有发起过集赞任务，快在上方选一个活动开始吧" />
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'

const route = useRoute(), router = useRouter()
const loggedIn = computed(() => !!getToken())
const templates = ref([]), myTasks = ref([])
const friendCode = ref(''), loaded = ref(false), starting = ref(null), boosting = ref('')

async function load() {
  try {
    templates.value = ((await get('/app/activity/list')).data || []).filter(a => a.activityType === 3)
    if (getToken()) myTasks.value = (await get('/app/activity/my/likes', {}, { silent: true })).data || []
  } finally { loaded.value = true }
}

function needLogin() {
  if (!getToken()) { router.push({ path: '/login', query: { redirect: route.fullPath } }); return true }
  return false
}

async function startTask(t) {
  if (needLogin()) return
  starting.value = t.id
  try {
    const r = await post(`/app/activity/${t.id}/like/start`)
    showSuccessToast('已发起，分享助力码给牌友吧')
    router.push('/like/' + r.data.id)
  } finally { starting.value = null }
}

async function boost(code) {
  if (needLogin()) return
  const c = String(code || '').trim().toUpperCase()
  if (!c) return
  boosting.value = 'input'
  try {
    const r = await post('/app/activity/like/code/' + encodeURIComponent(c))
    showSuccessToast(r.msg || '助力成功')
    friendCode.value = ''
    router.push('/like/' + r.data.id)
  } finally { boosting.value = '' }
}

async function copyCode(tk) {
  const url = location.origin + location.pathname + '#/like/' + tk.id
  try { await navigator.clipboard.writeText(`帮我在山城约掼点个赞！助力码：${tk.shareCode}，或打开 ${url}`) } catch { /* ignore */ }
  showToast('助力码已复制：' + tk.shareCode)
}

onMounted(load)
</script>
<style scoped>
.hero {
  margin: 12px 16px; border-radius: 16px; padding: 18px;
  background: linear-gradient(135deg, #ff3b30, #ff9500); color: #fff;
  box-shadow: 0 10px 24px rgba(255, 59, 48, 0.25);
}
.ht { font-size: 20px; font-weight: 700; margin-bottom: 6px; }
.hs { font-size: 13px; line-height: 1.55; opacity: .94; }
.binp { display: flex; gap: 8px; align-items: center; }
.bf { flex: 1; background: var(--ios-fill); border-radius: 10px; padding: 6px 12px; }
.tpl { display: flex; align-items: center; gap: 12px; }
.tpl-val {
  width: 68px; height: 68px; border-radius: 12px; flex-shrink: 0;
  background: rgba(255, 59, 48, 0.1); color: var(--ios-red);
  display: flex; flex-direction: column; align-items: center; justify-content: center;
}
.tpl-val b { font-size: 24px; line-height: 1; font-variant-numeric: tabular-nums; }
.tpl-val span { font-size: 11px; margin-top: 4px; }
.tpl-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.tname { font-size: 15px; font-weight: 600; }
.chips { display: flex; gap: 6px; flex-wrap: wrap; }
.ttop { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.prog-wrap { margin: 12px 0 8px; }
.tmeta { display: flex; justify-content: space-between; align-items: center; font-size: 13px; }
.scode { font-family: ui-monospace, monospace; letter-spacing: 1px; color: var(--ios-red); }
.tact { display: flex; justify-content: flex-end; gap: 8px; margin-top: 10px; }
</style>
