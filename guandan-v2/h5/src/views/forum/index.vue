<template>
  <div class="page forum-page">
    <div class="large-title">
      <span>掼蛋论坛</span>
      <div class="hd-acts">
        <van-badge :content="chatBadge || ''" max="99">
          <van-icon name="chat-o" size="23" color="var(--ios-text)" @click="goAuth('/chat')" />
        </van-badge>
        <van-button size="mini" round type="primary" color="#c81e1e" icon="edit" @click="goAuth('/forum/publish')">发帖</van-button>
      </div>
    </div>

    <div class="search-box">
      <van-search v-model="kw" shape="round" placeholder="搜索帖子、复盘、规则争议、找搭子..." @search="resetPosts" @clear="resetPosts" />
    </div>

    <!-- 8 大专区横滑卡片 -->
    <div class="sec-hd">
      <span>热门专区 ({{ zones.length }})</span>
      <small @click="zoneDrawer = true">全部专区 ›</small>
    </div>
    <div class="zone-scroll">
      <div v-for="z in zones" :key="z.id" class="z-card" :class="{ joined: z.joined }" @click="$router.push('/forum/zone/' + z.id)">
        <div class="z-ic"><van-icon :name="z.icon || 'chat-o'" /></div>
        <div class="z-nm ellipsis">{{ z.name }}</div>
        <div class="z-sub">
          <span>{{ z.postCount || 0 }}帖</span>
          <em v-if="z.myRole >= 1" class="mod-dot">版主</em>
          <em v-else-if="z.joined" class="join-dot">已加</em>
        </div>
      </div>
    </div>

    <!-- 广场流筛选 -->
    <div class="segment" style="margin:6px 14px 10px">
      <div v-for="t in TABS" :key="t.k" :class="{ on: tab === t.k }" @click="switchTab(t.k)">{{ t.n }}</div>
    </div>

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list v-model:loading="loading" :finished="finished" finished-text="已经到底啦~" @load="loadMore">
        <div v-for="p in posts" :key="p.id" class="card card-pad p-card" :class="{ sunk: p.isSunk === 1 }" @click="$router.push('/forum/post/' + p.id)">
          <div class="p-author">
            <div class="av" :style="{ background: RANK_COLORS[p.authorRank || 1] || '#94a3b8' }" @click.stop="$router.push('/member/' + p.memberId)">
              <img v-if="p.authorAvatar" :src="p.authorAvatar" alt="" />
              <template v-else>{{ (p.authorName || '牌').slice(0, 1) }}</template>
            </div>
            <div class="au-info">
              <div class="au-nm">
                <span>{{ p.authorName || '牌友' }}</span>
                <em v-if="p.authorZoneRole === 2" class="r-tag chief">首席版主</em>
                <em v-else-if="p.authorZoneRole === 1" class="r-tag mod">版主</em>
              </div>
              <small>{{ friendlyTime(p.lastReplyTime || p.createTime) }}</small>
            </div>
            <span class="z-tag" @click.stop="$router.push('/forum/zone/' + p.zoneId)">#{{ p.zoneName }}</span>
          </div>

          <div class="p-title">
            <span v-if="p.pinLevel === 2" class="b-tag top2">全站置顶</span>
            <span v-else-if="p.pinLevel === 1" class="b-tag top1">置顶</span>
            <span v-if="p.isEssence === 1" class="b-tag ess">精</span>
            <span v-if="p.isSunk === 1" class="b-tag sk">沉底</span>
            <span v-if="p.isLocked === 1" class="b-tag lk">锁</span>
            <span>{{ p.title }}</span>
          </div>
          <div class="p-desc line2">{{ p.content }}</div>

          <div class="p-foot">
            <span><van-icon name="eye-o" /> {{ p.viewCount || 0 }}</span>
            <span><van-icon name="comment-o" /> {{ p.commentCount || 0 }}</span>
            <span :class="{ on: p.liked }"><van-icon :name="p.liked ? 'good-job' : 'good-job-o'" /> {{ p.likeCount || 0 }}</span>
            <span v-if="p.tags" class="tags ellipsis">{{ p.tags.split(/[,，]/)[0] }}</span>
          </div>
        </div>
        <van-empty v-if="finished && !posts.length" :description="tab === 'mine' ? '您还没有加入专区，点上方专区加入后即可浏览与发帖' : '暂无相关帖子'" />
      </van-list>
    </van-pull-refresh>

    <!-- 全部专区抽屉 -->
    <van-popup v-model:show="zoneDrawer" position="bottom" round closeable :style="{ maxHeight: '78vh', padding: '14px' }">
      <div style="font-size:16px;font-weight:800;text-align:center;margin-bottom:10px">全部论坛专区</div>
      <div style="overflow-y:auto;max-height:62vh">
        <div v-for="z in zones" :key="z.id" class="zd-row" @click="zoneDrawer = false; $router.push('/forum/zone/' + z.id)">
          <div class="z-ic lg"><van-icon :name="z.icon || 'chat-o'" /></div>
          <div style="flex:1;min-width:0">
            <div style="font-weight:700;font-size:14.5px">{{ z.name }} <em v-if="z.postMode === 1" class="r-tag mod">仅版主发帖</em></div>
            <div class="footnote ellipsis">{{ z.intro }}</div>
            <div class="footnote">{{ z.memberCount || 0 }} 成员 · {{ z.postCount || 0 }} 帖</div>
          </div>
          <van-button size="mini" round :type="z.joined ? 'default' : 'primary'" :plain="z.joined" color="#c81e1e" @click.stop="quickJoin(z)">
            {{ z.joined ? '已加入' : '+ 加入' }}
          </van-button>
        </div>
      </div>
    </van-popup>

    <TabBar />
  </div>
</template>

<script setup>
defineOptions({ name: 'Forum' })
import { computed, onActivated, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import { friendlyTime, RANK_COLORS } from '@/utils'
import { useUserStore } from '@/store/user'
import TabBar from '@/components/TabBar.vue'

const TABS = [
  { k: 'recommend', n: '推荐' },
  { k: 'latest', n: '最新' },
  { k: 'essence', n: '精华' },
  { k: 'mine', n: '我的专区' }
]
const router = useRouter(), user = useUserStore()
const zones = ref([]), posts = ref([]), tab = ref('recommend'), kw = ref('')
const pageNum = ref(1), loading = ref(false), finished = ref(false), refreshing = ref(false), zoneDrawer = ref(false)
const chatBadge = computed(() => (user.imUnread || 0) + (user.friendApplies || 0))
const goAuth = p => router.push(getToken() ? p : { path: '/login', query: { redirect: p } })

async function loadZones() {
  zones.value = (await get('/app/forum/zones')).data || []
}
async function loadMore() {
  loading.value = true
  try {
    const r = await get('/app/forum/posts', { tab: tab.value, keyword: kw.value.trim() || undefined, pageNum: pageNum.value, pageSize: 12 })
    const rows = r.data?.records || []
    posts.value.push(...rows)
    pageNum.value++
    if (posts.value.length >= (r.data?.total || 0) || rows.length < 12) finished.value = true
  } finally { loading.value = false; refreshing.value = false }
}
function resetPosts() {
  posts.value = []; pageNum.value = 1; finished.value = false
  loadMore()
}
function switchTab(k) {
  if (k === 'mine' && !getToken()) return goAuth('/forum')
  tab.value = k; resetPosts()
}
async function onRefresh() { await Promise.all([loadZones(), user.load()]); resetPosts() }
async function quickJoin(z) {
  if (!getToken()) return goAuth('/forum/zone/' + z.id)
  const r = await post(`/app/forum/zones/${z.id}/join`)
  showSuccessToast(r.msg); loadZones()
}

onMounted(() => { loadZones(); user.load() })
onActivated(() => { loadZones(); user.load() })
</script>

<style scoped>
.hd-acts { display: flex; align-items: center; gap: 14px; }
.search-box :deep(.van-search) { background: transparent; padding: 0 14px 6px; }
.sec-hd { display: flex; justify-content: space-between; padding: 2px 16px 6px; font-size: 13px; font-weight: 700; color: var(--ios-text-2); }
.sec-hd small { color: #c81e1e; font-weight: 600; cursor: pointer; }
.zone-scroll { display: flex; gap: 9px; overflow-x: auto; padding: 0 14px 8px; scrollbar-width: none; }
.zone-scroll::-webkit-scrollbar { display: none; }
.z-card {
  flex: 0 0 98px; background: var(--ios-card); border-radius: 13px; padding: 10px 8px; text-align: center;
  border: 1px solid var(--ios-sep); display: flex; flex-direction: column; align-items: center; gap: 4px; cursor: pointer;
}
.z-card.joined { border-color: rgba(200, 30, 30, .28); }
.z-ic { width: 34px; height: 34px; border-radius: 10px; background: linear-gradient(135deg, #fee2e2, #fecaca); color: #b91c1c; font-size: 18px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.z-ic.lg { width: 42px; height: 42px; font-size: 20px; }
.z-nm { font-size: 12px; font-weight: 700; max-width: 100%; }
.z-sub { font-size: 10px; color: var(--ios-text-3); display: flex; align-items: center; gap: 3px; }
.mod-dot { font-style: normal; background: #fef3c7; color: #b45309; padding: 0 4px; border-radius: 4px; font-weight: 700; }
.join-dot { font-style: normal; background: #dcfce7; color: #15803d; padding: 0 4px; border-radius: 4px; }

.p-card { display: flex; flex-direction: column; gap: 7px; }
.p-card.sunk { opacity: .68; }
.p-author { display: flex; align-items: center; gap: 9px; }
.av { width: 34px; height: 34px; border-radius: 50%; color: #fff; font-weight: 700; font-size: 14px; display: flex; align-items: center; justify-content: center; overflow: hidden; flex-shrink: 0; }
.av img { width: 100%; height: 100%; object-fit: cover; }
.au-info { flex: 1; min-width: 0; }
.au-nm { font-size: 13px; font-weight: 600; display: flex; align-items: center; gap: 5px; }
.au-info small { font-size: 11px; color: var(--ios-text-3); }
.r-tag { font-style: normal; font-size: 9.5px; padding: 1px 5px; border-radius: 4px; font-weight: 700; }
.r-tag.chief { background: #fee2e2; color: #b91c1c; }
.r-tag.mod { background: #fef3c7; color: #b45309; }
.z-tag { font-size: 11px; color: #4338ca; background: rgba(79, 70, 229, .09); padding: 2px 8px; border-radius: 99px; flex-shrink: 0; }
.p-title { font-size: 15.5px; font-weight: 700; line-height: 1.4; display: flex; flex-wrap: wrap; align-items: center; gap: 5px; }
.b-tag { font-size: 10px; font-weight: 800; padding: 1px 6px; border-radius: 4px; color: #fff; }
.b-tag.top2 { background: #dc2626; } .b-tag.top1 { background: #ea580c; }
.b-tag.ess { background: linear-gradient(135deg, #f59e0b, #b45309); }
.b-tag.sk { background: #64748b; } .b-tag.lk { background: #475569; }
.p-desc { font-size: 13px; color: var(--ios-text-2); line-height: 1.5; }
.line2 { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.p-foot { display: flex; align-items: center; gap: 14px; font-size: 12px; color: var(--ios-text-3); padding-top: 2px; }
.p-foot .on { color: #c81e1e; font-weight: 600; }
.p-foot .tags { margin-left: auto; max-width: 110px; font-size: 11px; color: #991b1b; }
.zd-row { display: flex; align-items: center; gap: 10px; padding: 11px 4px; border-bottom: .5px solid var(--ios-sep); }
</style>
