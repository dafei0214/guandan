<template>
  <div class="page no-tab">
    <NavBar />
    <template v-if="a">
      <div class="head">
        <div class="chips"><span class="chip" :class="CC[a.category]">{{ dictLabel(dict, 'gd_article_category', a.category) }}</span></div>
        <h1>{{ a.title }}</h1>
        <div class="footnote">{{ a.author }} · {{ fmt(a.createTime, 'YYYY-MM-DD') }} · {{ a.viewCount }} 阅读</div>
      </div>
      <div class="card card-pad"><ArticleBody :text="a.content" /></div>
      <div ref="endRef" class="end footnote">
        <template v-if="readMsg">{{ readMsg }}</template>
        <template v-else>— 读到这里就完成啦 —</template>
      </div>
      <div v-if="course" class="card card-pad course" @click="$router.push('/course/' + course.id)">
        <img :src="course.cover" />
        <div class="main"><div class="caption">配套认证课程</div><b class="ellipsis">{{ course.name }}</b><div class="footnote">{{ course.teacher }} · {{ fmt(course.startTime, 'M月D日') }} 开课</div></div>
        <van-button size="small" round type="primary">去报名</van-button>
      </div>
      <template v-if="related.length">
        <div class="section-title">相关阅读</div>
        <van-cell-group inset>
          <van-cell v-for="r in related" :key="r.id" :title="r.title" :label="r.summary" is-link @click="go(r.id)" />
        </van-cell-group>
      </template>
      <div style="height:24px" />
    </template>
  </div>
</template>
<script setup>
import { nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import { fmt, useDict, dictLabel } from '@/utils'
import NavBar from '@/components/NavBar.vue'
import ArticleBody from '@/components/ArticleBody.vue'
const CC = { 1: 'green', 2: 'blue', 3: 'orange', 4: 'red' }
const route = useRoute(), router = useRouter()
const dict = useDict('gd_article_category')
const a = ref(null), course = ref(null), related = ref([]), endRef = ref(null), readMsg = ref('')
let io = null, dwell = null, reported = false
/** 读完判定：滚动到文末，或停留 20 秒 */
async function report() {
  if (reported || !getToken()) return
  reported = true
  try { const r = await post(`/app/school/articles/${a.value.id}/read`, null, { silent: true }); readMsg.value = r.msg; if (r.msg.includes('+')) showToast(r.msg) } catch { /* ignore */ }
}
function cleanup() { io?.disconnect(); clearTimeout(dwell) }
async function load() {
  cleanup(); reported = false; readMsg.value = ''
  const r = (await get('/app/school/articles/' + route.params.id)).data
  a.value = r.article; course.value = r.course; related.value = r.related || []
  await nextTick()
  if ('IntersectionObserver' in window && endRef.value) { io = new IntersectionObserver(es => es[0].isIntersecting && report()); io.observe(endRef.value) }
  dwell = setTimeout(report, 20000)
}
const go = id => router.replace('/school/' + id)
watch(() => route.params.id, id => id && load(), { immediate: true })
onBeforeUnmount(cleanup)
</script>
<style scoped>
.head { padding: 16px 20px 12px; } .head h1 { font-size: 24px; line-height: 1.35; margin: 8px 0 6px; }
.end { text-align: center; padding: 6px 0 16px; }
.course { display: flex; align-items: center; gap: 12px; }
.course img { width: 64px; height: 48px; border-radius: 8px; object-fit: cover; flex-shrink: 0; }
.course .main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.course .van-button { flex-shrink: 0; white-space: nowrap; }
</style>
