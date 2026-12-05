<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="c">
      <img :src="c.cover" class="hero" />
      <div class="head">
        <div class="chips"><span class="chip" :class="COURSE_STATUS[c.status][1]">{{ COURSE_STATUS[c.status][0] }}</span><span class="chip blue">{{ dictLabel(dict, 'gd_course_type', c.courseType) }}</span></div>
        <h2>{{ c.name }}</h2>
      </div>
      <van-cell-group inset>
        <van-cell icon="user-o" title="讲师" :value="c.teacher + (c.instructorId ? '（官方认证）' : '')" :is-link="!!c.instructorId" :to="c.instructorId ? '/instructor/' + c.instructorId : undefined" />
        <van-cell icon="clock-o" title="开课时间" :value="friendlyTime(c.startTime)" />
        <van-cell icon="notes-o" title="课时" :value="c.hours + ' 课时'" />
        <van-cell icon="location-o" title="上课基地" :value="c.baseName" is-link :to="'/base/' + c.baseId" />
        <van-cell icon="friends-o" title="名额" :value="c.signupCount + ' / ' + c.capacity" />
        <van-cell v-if="c.certificate" icon="certificate" title="结业认证" :value="c.certificate" />
      </van-cell-group>
      <div class="section-title">课程介绍</div>
      <div class="card card-pad text">{{ c.intro || '暂无介绍' }}</div>
      <template v-if="arts.length">
        <div class="section-title">课前预习 · 掼蛋学堂<span class="more" @click="$router.push('/school')">更多</span></div>
        <van-cell-group inset>
          <van-cell v-for="x in arts" :key="x.id" :title="x.title" :label="x.summary" is-link :to="'/school/' + x.id" />
        </van-cell-group>
      </template>
      <div style="height:80px" />
      <div class="bottom-bar">
        <van-button v-if="c.signed" round block disabled>已报名</van-button>
        <van-button v-else-if="c.status === 0" round block type="primary" @click="signup">立即报名</van-button>
        <van-button v-else round block disabled>{{ COURSE_STATUS[c.status][0] }}</van-button>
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
import { friendlyTime, COURSE_STATUS, useDict, dictLabel } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const route = useRoute(), router = useRouter()
const c = ref(null), arts = ref([])
const dict = useDict('gd_course_type')
async function load() {
  c.value = (await get('/app/courses/' + route.params.id)).data
  arts.value = (await get('/app/school/articles', { courseId: route.params.id, pageSize: 5 }, { silent: true })).data.records
}
async function signup() {
  if (!getToken()) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  await showConfirmDialog({ title: '课程报名', message: `报名「${c.value.name}」，开课前基地将电话联系您确认。` })
  await post(`/app/courses/${c.value.id}/signup`); showSuccessToast('报名成功'); load()
}
onMounted(load)
</script>
<style scoped>
.hero { width: 100%; aspect-ratio: 16 / 8; object-fit: cover; display: block; }
.head { padding: 14px 20px 12px; } .head h2 { margin: 8px 0 0; font-size: 24px; }
.chips { display: flex; gap: 6px; }
.text { line-height: 1.65; white-space: pre-wrap; }
</style>
