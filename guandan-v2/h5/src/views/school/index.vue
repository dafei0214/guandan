<template>
  <div class="page no-tab">
    <NavBar />
    <van-search v-model="keyword" shape="round" placeholder="搜索规则、技巧" @search="reset" @clear="reset" />
    <van-tabs v-model:active="cat" shrink line-width="20" @change="reset">
      <van-tab title="全部" :name="0" />
      <van-tab v-for="c in dict.gd_article_category || []" :key="c.value" :title="c.text" :name="c.value" />
    </van-tabs>
    <div class="card card-pad tip" style="justify-content:space-between;background:linear-gradient(135deg,rgba(185,28,28,.08),rgba(79,70,229,.08));color:#1e293b">
      <span style="font-weight:700;color:#991b1b" @click="$router.push('/kb')">📚 权威知识库 & 答题</span>
      <span style="color:#4338ca;font-weight:700" @click="$router.push('/ai')">🤖 AI 问答助手 ›</span>
    </div>
    <div class="card card-pad tip" @click="$router.push('/mine/tasks')"><van-icon name="gold-coin-o" /> 读完一篇文章可得掼豆，每天最多 3 篇<van-icon name="arrow" class="ml" /></div>
    <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
      <div v-for="x in list" :key="x.id" class="card card-pad art" @click="$router.push('/school/' + x.id)">
        <div class="main">
          <div class="t">{{ x.title }}</div>
          <div class="caption sm">{{ x.summary }}</div>
          <div class="footnote meta">
            <span class="chip" :class="CC[x.category]">{{ dictLabel(dict, 'gd_article_category', x.category) }}</span>
            <span v-if="x.recommend === 1" class="chip red">推荐</span>
            <span>{{ x.author }}</span><span>{{ x.viewCount }} 阅读</span>
          </div>
          <div v-if="x.courseName" class="footnote course"><van-icon name="certificate" /> 配套课程：{{ x.courseName }}</div>
        </div>
      </div>
      <van-empty v-if="state.finished && !list.length" description="没有找到相关文章" />
    </van-list>
  </div>
</template>
<script setup>
import { ref } from 'vue'
import { useDict, dictLabel } from '@/utils'
import { useList } from '@/utils/useList'
import NavBar from '@/components/NavBar.vue'
const CC = { 1: 'green', 2: 'blue', 3: 'orange', 4: 'red' }
const dict = useDict('gd_article_category')
const cat = ref(0), keyword = ref('')
const { list, state, onLoad, reset } = useList('/app/school/articles', () => ({ category: cat.value || undefined, keyword: keyword.value || undefined }), 10)
</script>
<style scoped>
.tip { display: flex; align-items: center; gap: 6px; font-size: 13px; color: var(--ios-orange); margin-top: 12px; } .ml { margin-left: auto; color: var(--ios-text-3); }
.t { font-size: 17px; font-weight: 600; line-height: 1.4; }
.sm { margin: 4px 0 8px; line-height: 1.5; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.meta { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
.course { margin-top: 6px; color: var(--ios-blue); }
:deep(.van-tabs__nav) { background: transparent; } :deep(.van-search) { background: transparent; }
</style>
