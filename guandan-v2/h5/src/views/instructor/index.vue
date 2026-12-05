<template>
  <div class="page no-tab">
    <NavBar title="认证讲师与裁判" />
    <div class="segment" style="margin-top:12px">
      <div :class="{ on: roleType === null }" @click="setRole(null)">全部</div>
      <div :class="{ on: roleType === 1 }" @click="setRole(1)">认证讲师</div>
      <div :class="{ on: roleType === 2 }" @click="setRole(2)">认证裁判</div>
      <div :class="{ on: roleType === 3 }" @click="setRole(3)">双栖导师</div>
    </div>

    <van-pull-refresh v-model="refreshing" @refresh="load">
      <div v-for="ins in list" :key="ins.id" class="card card-pad icard" @click="$router.push('/instructor/' + ins.id)">
        <div class="av-wrap">
          <img v-if="ins.avatar" :src="ins.avatar" class="av" />
          <div v-else class="av fallback">{{ (ins.name || '师').slice(0, 1) }}</div>
          <span v-if="ins.verified === 1" class="v-badge" title="官方核验">✓</span>
        </div>
        <div class="main">
          <div class="name-row">
            <b>{{ ins.name }}</b>
            <span v-if="ins.verified === 1" class="chip blue">官方核验</span>
            <span class="chip orange">{{ ROLE[ins.roleType] || '导师' }}</span>
          </div>
          <div class="caption">{{ ins.title }}<template v-if="ins.orgName"> · {{ ins.orgName }}</template></div>
          <div class="spec ellipsis">擅长：{{ ins.specialty || '现代竞技掼蛋规则与战术' }}</div>
          <div class="meta">
            <span>编号 {{ ins.certNo }}</span>
            <span>授课 {{ ins.courseCount || 0 }}</span>
            <span>执裁 {{ ins.eventCount || 0 }}</span>
          </div>
        </div>
        <van-icon name="arrow" color="var(--ios-text-3)" />
      </div>
      <van-empty v-if="loaded && !list.length" description="暂无认证讲师或裁判档案" />
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { get } from '@/api/request'
import NavBar from '@/components/NavBar.vue'

const ROLE = { 1: '认证讲师', 2: '认证裁判', 3: '讲师兼裁判' }
const roleType = ref(null), list = ref([]), refreshing = ref(false), loaded = ref(false)

async function load() {
  try {
    list.value = (await get('/app/v25/instructors', { roleType: roleType.value ?? undefined })).data || []
  } finally { refreshing.value = false; loaded.value = true }
}
function setRole(r) { roleType.value = r; load() }

onMounted(load)
</script>
<style scoped>
.icard { display: flex; align-items: center; gap: 14px; }
.av-wrap { position: relative; flex-shrink: 0; }
.av { width: 64px; height: 64px; border-radius: 50%; object-fit: cover; display: block; }
.av.fallback { background: linear-gradient(135deg, #007aff, #5ac8fa); color: #fff; font-size: 26px; font-weight: 700; display: flex; align-items: center; justify-content: center; }
.v-badge {
  position: absolute; right: 0; bottom: 0; width: 20px; height: 20px; border-radius: 50%;
  background: var(--ios-blue); color: #fff; font-size: 11px; font-weight: 800;
  display: flex; align-items: center; justify-content: center; border: 2px solid var(--ios-card);
}
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.name-row { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.name-row b { font-size: 17px; }
.spec { font-size: 13px; color: var(--ios-text); }
.meta { display: flex; gap: 12px; font-size: 12px; color: var(--ios-text-3); font-variant-numeric: tabular-nums; }
</style>
