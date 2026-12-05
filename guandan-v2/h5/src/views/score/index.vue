<template>
  <div class="page no-tab">
    <NavBar />
    <div class="card card-pad intro">
      <b>掼蛋记分本</b>
      <div class="footnote">线下打牌时记录每局头游和结果，自动按规则升级、记录打几、判断过 A。只记级数，不涉及任何输赢金额。</div>
      <van-button round block type="primary" icon="plus" style="margin-top:10px" @click="show = true">开一场新记分</van-button>
    </div>
    <van-pull-refresh v-model="refreshing" @refresh="load">
      <div v-for="g in list" :key="g.id" class="card card-pad gm" @click="$router.push('/score/' + g.id)">
        <div class="main">
          <div class="t"><b>{{ g.title }}</b><span class="chip" :class="g.status === 1 ? 'green' : 'orange'">{{ g.status === 1 ? (g.winner === 'A' ? g.teamA : g.teamB) + ' 过A' : '进行中' }}</span></div>
          <div class="vs"><span>{{ g.teamA }} <b>{{ L(g.levelA) }}</b></span><span class="footnote">vs</span><span><b>{{ L(g.levelB) }}</b> {{ g.teamB }}</span></div>
          <div class="footnote">{{ g.roundCount }} 局 · {{ fmt(g.updateTime || g.createTime) }}</div>
        </div>
        <van-icon name="arrow" color="var(--ios-text-3)" />
      </div>
      <van-empty v-if="loaded && !list.length" description="还没有记分" />
    </van-pull-refresh>
    <van-popup v-model:show="show" round position="bottom" closeable>
      <div class="pop">
        <div class="ptitle">新记分</div>
        <van-cell-group inset style="margin:0">
          <van-field v-model="f.teamA" label="A 队" placeholder="如：老张/小李" />
          <van-field v-model="f.teamB" label="B 队" placeholder="如：阿强/大刘" />
          <van-field v-model="f.title" label="标题" placeholder="选填，默认 A队 vs B队" />
        </van-cell-group>
        <van-button round block type="primary" style="margin-top:16px" :loading="busy" @click="create">开始记分（双方从 2 打起）</van-button>
      </div>
    </van-popup>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { get, post } from '@/api/request'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const router = useRouter()
const list = ref([]), refreshing = ref(false), loaded = ref(false), show = ref(false), busy = ref(false)
const f = reactive({ teamA: '', teamB: '', title: '' })
const L = l => ({ 11: 'J', 12: 'Q', 13: 'K', 14: 'A' }[l] || l)
async function load() { try { list.value = (await get('/app/score')).data } finally { refreshing.value = false; loaded.value = true } }
async function create() {
  busy.value = true
  try { const g = (await post('/app/score', f)).data; show.value = false; router.push('/score/' + g.id) } finally { busy.value = false }
}
onMounted(load)
</script>
<style scoped>
.intro { margin-top: 12px; display: flex; flex-direction: column; gap: 6px; }
.gm { display: flex; align-items: center; gap: 10px; }
.main { flex: 1; min-width: 0; }
.t { display: flex; justify-content: space-between; gap: 8px; align-items: center; }
.vs { display: flex; gap: 10px; align-items: baseline; margin: 6px 0 2px; font-size: 15px; }
.vs b { font-size: 20px; color: var(--ios-red); }
.pop { padding: 22px 16px calc(16px + env(safe-area-inset-bottom)); }
.ptitle { font-size: 17px; font-weight: 600; text-align: center; margin-bottom: 14px; }
</style>
