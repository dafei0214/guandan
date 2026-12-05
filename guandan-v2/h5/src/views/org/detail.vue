<template>
  <div class="page no-tab">
    <NavBar title="组织主页" />
    <template v-if="org">
      <div class="hero-wrap">
        <img :src="org.cover || '/api/files/seed/base5.png'" class="hero" />
        <div class="hero-mask" />
        <div class="hero-info">
          <div class="chips">
            <span class="chip" :class="org.orgType === 1 ? 'blue' : 'orange'">{{ org.orgType === 1 ? '竞技俱乐部' : '连锁门店' }}</span>
            <span class="chip green">官方认证</span>
          </div>
          <h2>{{ org.name }}</h2>
          <div class="sub">{{ org.city }} · {{ org.address }}</div>
        </div>
      </div>

      <div class="card stats">
        <div><b>{{ org.memberCount || 0 }}</b><span>在籍成员</span></div>
        <div><b>{{ bases.length }}</b><span>旗下基地</span></div>
        <div><b>{{ events.length }}</b><span>主办赛事</span></div>
      </div>

      <van-cell-group inset>
        <van-cell icon="manager-o" title="负责人" :value="org.contact || '官方运营'" />
        <van-cell icon="phone-o" title="联系电话" :value="org.phone" is-link :url="'tel:' + org.phone" />
        <van-cell icon="location-o" title="总部地址" :label="org.address" />
      </van-cell-group>

      <div class="section-title">组织简介</div>
      <div class="card card-pad text">{{ org.intro || '致力于推广健康绿色掼蛋智力竞技，欢迎同城牌友加入交流。' }}</div>

      <template v-if="bases.length">
        <div class="section-title">旗下合作基地</div>
        <div class="card">
          <div v-for="b in bases" :key="b.id" class="row" @click="$router.push('/base/' + b.id)">
            <img :src="b.cover" class="thumb" />
            <div class="main">
              <div class="t ellipsis">{{ b.name }}</div>
              <div class="caption ellipsis">{{ b.address }}</div>
              <div class="footnote">{{ b.tableCount }} 张牌桌 · {{ b.businessHours }}</div>
            </div>
            <van-icon name="arrow" color="var(--ios-text-3)" />
          </div>
        </div>
      </template>

      <template v-if="events.length">
        <div class="section-title">主办赛事</div>
        <div class="card">
          <div v-for="ev in events" :key="ev.id" class="row" @click="$router.push('/event/' + ev.id)">
            <img :src="ev.cover" class="thumb" />
            <div class="main">
              <div class="t ellipsis">{{ ev.name }}</div>
              <div class="caption">{{ friendlyTime(ev.startTime) }}</div>
              <div class="footnote">已报 {{ ev.signupCount }}/{{ ev.maxPlayers }} · {{ Number(ev.feeAmount) > 0 ? '¥' + ev.feeAmount : '免费赛' }}</div>
            </div>
            <span class="chip" :class="EVENT_STATUS[ev.status]?.[1]">{{ EVENT_STATUS[ev.status]?.[0] }}</span>
          </div>
        </div>
      </template>

      <template v-if="members.length">
        <div class="section-title">活跃成员（{{ members.length }}）</div>
        <div class="card card-pad m-grid">
          <div v-for="m in members" :key="m.id" class="m-item" @click="$router.push('/member/' + m.memberId)">
            <div class="m-av" :style="{ background: RANK_COLORS[m.rankLevel || 1] }">{{ (m.memberName || '牌').slice(0, 1) }}</div>
            <div class="m-nm ellipsis">{{ m.memberName || '会员' }}</div>
            <div class="footnote">{{ ROLE_TEXT[m.orgRole] || '成员' }}</div>
          </div>
        </div>
      </template>

      <div style="height:82px" />
      <div class="bottom-bar">
        <van-button round block :type="org.joined ? 'default' : 'primary'" :plain="org.joined" :loading="busy" @click="toggleJoin">
          {{ org.joined ? '已加入 · 退出组织' : '加入该组织' }}
        </van-button>
      </div>
    </template>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import { EVENT_STATUS, friendlyTime, RANK_COLORS } from '@/utils'
import NavBar from '@/components/NavBar.vue'

const ROLE_TEXT = { 1: '负责人', 2: '管理员', 3: '成员' }
const route = useRoute(), router = useRouter()
const org = ref(null), bases = ref([]), events = ref([]), members = ref([]), busy = ref(false)

async function load() {
  const r = await get('/app/v25/orgs/' + route.params.id)
  org.value = r.data.org; bases.value = r.data.bases || []; events.value = r.data.events || []; members.value = r.data.members || []
}

async function toggleJoin() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  if (org.value.joined) {
    await showConfirmDialog({ title: '退出组织', message: `确定退出「${org.value.name}」吗？` })
  }
  busy.value = true
  try {
    const r = await post(`/app/v25/orgs/${org.value.id}/join`)
    showSuccessToast(r.msg)
    await load()
  } finally { busy.value = false }
}

onMounted(load)
</script>
<style scoped>
.hero-wrap { position: relative; aspect-ratio: 16 / 9; overflow: hidden; margin-bottom: 12px; }
.hero { width: 100%; height: 100%; object-fit: cover; display: block; }
.hero-mask { position: absolute; inset: 0; background: linear-gradient(to top, rgba(0,0,0,.78) 10%, transparent 65%); }
.hero-info { position: absolute; left: 18px; right: 18px; bottom: 14px; color: #fff; }
.hero-info h2 { margin: 6px 0 2px; font-size: 24px; }
.hero-info .sub { font-size: 13px; opacity: .88; }
.chips { display: flex; gap: 6px; }
.stats { display: grid; grid-template-columns: repeat(3, 1fr); padding: 14px 0; }
.stats > div { display: flex; flex-direction: column; align-items: center; gap: 2px; }
.stats > div + div { border-left: .5px solid var(--ios-sep); }
.stats b { font-size: 20px; font-variant-numeric: tabular-nums; }
.stats span { font-size: 12px; color: var(--ios-text-2); }
.text { line-height: 1.65; white-space: pre-wrap; }
.row { display: flex; align-items: center; gap: 12px; padding: 12px 16px; position: relative; }
.row + .row::before { content: ''; position: absolute; top: 0; left: 84px; right: 0; border-top: .5px solid var(--ios-sep); }
.thumb { width: 56px; height: 56px; border-radius: 10px; object-fit: cover; flex-shrink: 0; }
.main { flex: 1; min-width: 0; }
.main .t { font-weight: 600; margin-bottom: 2px; }
.m-grid { display: grid; grid-template-columns: repeat(5, 1fr); gap: 12px 6px; }
.m-item { display: flex; flex-direction: column; align-items: center; gap: 4px; min-width: 0; }
.m-av { width: 42px; height: 42px; border-radius: 50%; color: #fff; font-weight: 700; display: flex; align-items: center; justify-content: center; }
.m-nm { font-size: 12px; max-width: 100%; }
</style>
