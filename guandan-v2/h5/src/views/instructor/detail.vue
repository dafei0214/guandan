<template>
  <div class="page no-tab">
    <NavBar title="导师 / 裁判档案" />
    <template v-if="ins">
      <div class="hero">
        <div class="av-wrap">
          <img v-if="ins.avatar" :src="ins.avatar" class="av" />
          <div v-else class="av fallback">{{ (ins.name || '师').slice(0, 1) }}</div>
          <span v-if="ins.verified === 1" class="v-badge">✓</span>
        </div>
        <h2>{{ ins.name }}</h2>
        <div class="title">{{ ins.title }}</div>
        <div class="chips">
          <span v-if="ins.verified === 1" class="chip-v">✓ 官方蓝V核验</span>
          <span class="chip-r">{{ ROLE[ins.roleType] || '认证导师' }}</span>
          <span class="chip-r">{{ LEVEL[ins.certLevel] || '省级认证' }}</span>
        </div>
      </div>

      <div class="card stats">
        <div><b>{{ ins.courseCount || 0 }}</b><span>累计授课</span></div>
        <div><b>{{ ins.eventCount || 0 }}</b><span>执裁场次</span></div>
        <div><b>{{ courses.length }}</b><span>在授课程</span></div>
      </div>

      <van-cell-group inset>
        <van-cell icon="certificate" title="官方认证编号" :value="ins.certNo" />
        <van-cell v-if="ins.orgName" icon="cluster-o" title="所属组织" :value="ins.orgName" :is-link="!!ins.orgId" :to="ins.orgId ? '/org/' + ins.orgId : undefined" />
        <van-cell icon="star-o" title="擅长领域" :label="ins.specialty || '现代竞技掼蛋规则与战术'" />
      </van-cell-group>

      <div class="section-title">个人履历与简介</div>
      <div class="card card-pad text">{{ ins.bio || '经智弈掼蛋竞技平台官方核验认证，长期深耕智力竞技教学与执裁工作。' }}</div>

      <div class="section-title">主讲课程（{{ courses.length }}）</div>
      <div v-if="courses.length" class="card">
        <div v-for="c in courses" :key="c.id" class="crow" @click="$router.push('/course/' + c.id)">
          <img :src="c.cover" class="cimg" />
          <div class="cmain">
            <div class="ct ellipsis">{{ c.name }}</div>
            <div class="caption">{{ friendlyTime(c.startTime) }} · {{ c.hours }} 课时</div>
            <div class="footnote">{{ c.baseName || '合作基地' }} · 已报 {{ c.signupCount }}/{{ c.capacity }}</div>
          </div>
          <van-icon name="arrow" color="var(--ios-text-3)" />
        </div>
      </div>
      <van-empty v-else image-size="64" description="暂无排期中的公开课程" />
    </template>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { get } from '@/api/request'
import { friendlyTime } from '@/utils'
import NavBar from '@/components/NavBar.vue'

const ROLE = { 1: '认证讲师', 2: '认证裁判', 3: '讲师兼裁判' }
const LEVEL = { 1: '国家级认证', 2: '省级认证', 3: '市级认证' }
const route = useRoute()
const ins = ref(null), courses = ref([])

onMounted(async () => {
  const r = await get('/app/v25/instructors/' + route.params.id)
  ins.value = r.data.instructor
  courses.value = r.data.courses || []
})
</script>
<style scoped>
.hero {
  margin: 12px 16px; border-radius: 18px; padding: 26px 18px 22px; text-align: center;
  background: linear-gradient(145deg, #1b2838, #12151f 65%, #1e1c24); color: #fff;
}
.av-wrap { position: relative; width: 82px; height: 82px; margin: 0 auto 12px; }
.av { width: 82px; height: 82px; border-radius: 50%; object-fit: cover; border: 3px solid rgba(255,255,255,.25); }
.av.fallback { background: linear-gradient(135deg, #007aff, #5ac8fa); color: #fff; font-size: 34px; font-weight: 700; display: flex; align-items: center; justify-content: center; }
.v-badge {
  position: absolute; right: 0; bottom: 0; width: 24px; height: 24px; border-radius: 50%;
  background: #0a84ff; color: #fff; font-size: 13px; font-weight: 800;
  display: flex; align-items: center; justify-content: center; border: 2px solid #12151f;
}
.hero h2 { margin: 0; font-size: 24px; }
.title { font-size: 13px; color: #d1d1d6; margin-top: 4px; }
.chips { display: flex; justify-content: center; gap: 6px; margin-top: 12px; flex-wrap: wrap; }
.chip-v { padding: 3px 10px; border-radius: 999px; background: rgba(10,132,255,.26); color: #64d2ff; font-size: 12px; font-weight: 600; }
.chip-r { padding: 3px 10px; border-radius: 999px; background: rgba(255,255,255,.12); color: #e5e5ea; font-size: 12px; }
.stats { display: grid; grid-template-columns: repeat(3, 1fr); padding: 14px 0; }
.stats > div { display: flex; flex-direction: column; align-items: center; gap: 2px; }
.stats > div + div { border-left: .5px solid var(--ios-sep); }
.stats b { font-size: 20px; font-variant-numeric: tabular-nums; }
.stats span { font-size: 12px; color: var(--ios-text-2); }
.text { line-height: 1.7; white-space: pre-wrap; }
.crow { display: flex; align-items: center; gap: 12px; padding: 12px 16px; position: relative; }
.crow + .crow::before { content: ''; position: absolute; top: 0; left: 86px; right: 0; border-top: .5px solid var(--ios-sep); }
.cimg { width: 58px; height: 58px; border-radius: 10px; object-fit: cover; flex-shrink: 0; }
.cmain { flex: 1; min-width: 0; } .ct { font-weight: 600; margin-bottom: 2px; }
</style>
