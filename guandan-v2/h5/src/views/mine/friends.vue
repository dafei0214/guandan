<template>
  <div class="page no-tab">
    <NavBar title="我的牌友" />
    <van-tabs v-model:active="tab" sticky shrink color="#ff3b30" @change="load">
      <van-tab v-for="t in TABS" :key="t[0]" :name="t[0]" :title="t[1]" />
    </van-tabs>
    <p class="footnote tip">{{ TIP[tab] }}</p>
    <van-pull-refresh v-model="refreshing" @refresh="load">
      <div v-if="list.length" class="card">
        <div v-for="f in list" :key="f.id" class="row" @click="$router.push('/member/' + f.id)">
          <span class="av" :style="{ background: RANK_COLORS[f.rankLevel] }">{{ f.nickname?.slice(0, 1) }}</span>
          <div class="mid">
            <div class="ellipsis nm">{{ f.nickname }}</div>
            <div class="caption">{{ RANKS[f.rankLevel] }} · 信用 {{ f.creditScore }}<span v-if="f.games"> · 同局 {{ f.games }} 次</span></div>
          </div>
          <van-button size="small" round :type="f.isFollowing ? 'default' : 'primary'" :plain="f.isFollowing" @click.stop="toggle(f)">
            {{ f.isFollowing ? (f.followsMe ? '互相关注' : '已关注') : (f.followsMe ? '回关' : '关注') }}
          </van-button>
        </div>
      </div>
      <van-empty v-else-if="loaded" image="search" :description="EMPTY[tab]" />
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showToast } from 'vant'
import { get, post } from '@/api/request'
import { RANKS, RANK_COLORS } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const route = useRoute()
const TABS = [['friends', '互关牌友'], ['partners', '常约牌友'], ['following', '我关注的'], ['followers', '关注我的']]
const TIP = { friends: '互相关注即为牌友，可一键邀请约局、组队报名赛事', partners: '按一起打过的局数排序，关注后更方便邀请', following: '你关注的人', followers: '关注你的人，回关即成为牌友' }
const EMPTY = { friends: '还没有互关牌友', partners: '还没有一起打过牌的人，去约一局吧', following: '还没有关注任何人', followers: '还没有人关注你' }
const tab = ref(route.query.tab || 'friends'), list = ref([]), loaded = ref(false), refreshing = ref(false)
async function load() { list.value = (await get('/app/social/friends', { type: tab.value })).data; loaded.value = true; refreshing.value = false }
async function toggle(f) { const r = await post(`/app/social/follow/${f.id}?on=${!f.isFollowing}`); showToast(r.msg); load() }
onMounted(load)
</script>
<style scoped>
.tip { margin: 8px 20px 6px; }
.row { display: flex; align-items: center; gap: 12px; padding: 12px 16px; position: relative; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 68px; right: 0; border-top: .5px solid var(--ios-sep); }
.av { width: 40px; height: 40px; border-radius: 50%; color: #fff; font-weight: 600; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.mid { flex: 1; min-width: 0; } .nm { font-weight: 600; }
</style>
