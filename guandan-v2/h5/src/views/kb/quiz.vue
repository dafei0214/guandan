<template>
  <div class="page no-tab quiz-page">
    <NavBar title="每日一题赚掼豆" />

    <div class="qz-banner">
      <div>
        <div class="qb-t">掼蛋规则科普闯关</div>
        <div class="qb-s">今日已领豆 <b>{{ rewardedToday }}/{{ dailyLimit }}</b> 题 · 答对即奖不可提现掼豆</div>
      </div>
      <van-icon name="gold-coin" size="34" color="#fde047" />
    </div>

    <div class="diff-bar">
      <span v-for="d in DIFFS" :key="d.v" :class="{ on: diff === d.v }" @click="diff = d.v; load()">{{ d.l }}</span>
    </div>

    <div v-if="cur" class="card card-pad q-card">
      <div class="q-meta">
        <span class="chip" :class="cur.difficulty === 3 ? 'red' : cur.difficulty === 2 ? 'orange' : 'green'">
          {{ ({ 1:'入门', 2:'进阶', 3:'裁判级' })[cur.difficulty] || '入门' }}
        </span>
        <span class="chip gray">{{ cur.clauseNo || '权威规则' }}</span>
        <span class="q-bean">+{{ cur.beanReward || 5 }} 掼豆</span>
        <span class="q-idx">{{ idx + 1 }} / {{ items.length }}</span>
      </div>
      <div class="q-stem">{{ cur.question }}</div>

      <div class="opts">
        <button v-for="op in ['A','B','C','D']" :key="op" type="button" class="opt" :class="optClass(op)" :disabled="busy" @click="choose(op)">
          <span class="op-k">{{ op }}</span>
          <span class="op-v">{{ cur['option' + op] }}</span>
        </button>
      </div>

      <div v-if="cur.done" class="exp-box" :class="cur.correct ? 'ok' : 'err'">
        <div class="exp-hd">
          <b>{{ cur.correct ? '✓ 回答正确' : `✕ 回答错误（正确答案：${cur.answer}）` }}</b>
          <span v-if="cur.beansAwarded > 0" class="got-b">+{{ cur.beansAwarded }} 豆已到账</span>
        </div>
        <p>{{ cur.explanation }}</p>
        <div v-if="cur.docId" class="exp-link" @click="$router.push('/kb/doc/' + cur.docId)">查看权威出处原文 ›</div>
      </div>

      <div class="q-nav">
        <van-button round size="small" plain :disabled="idx <= 0" @click="idx--">上一题</van-button>
        <van-button round size="small" type="primary" color="#c81e1e" :disabled="idx >= items.length - 1" @click="idx++">下一题</van-button>
      </div>
    </div>
    <van-empty v-else description="暂无题目" />

    <!-- 题号快选 -->
    <div v-if="items.length" class="card card-pad dots">
      <span v-for="(it, i) in items" :key="it.id" class="dot" :class="{ on: i === idx, ok: it.done && it.correct, err: it.done && !it.correct }" @click="idx = i">{{ i + 1 }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import { getToken } from '@/utils/auth'
import NavBar from '@/components/NavBar.vue'

const DIFFS = [{ v: 0, l: '全部题库' }, { v: 1, l: '入门' }, { v: 2, l: '进阶' }, { v: 3, l: '裁判级' }]
const route = useRoute(), router = useRouter()
const diff = ref(0), items = ref([]), idx = ref(0), rewardedToday = ref(0), dailyLimit = ref(3), busy = ref(false)
const cur = computed(() => items.value[idx.value] || null)

function optClass(op) {
  const c = cur.value
  if (!c || !c.done) return ''
  if (op === c.answer) return 'right'
  if (op === c.chosen && !c.correct) return 'wrong'
  return ''
}

async function load() {
  const r = await get('/app/kb/quizzes', { difficulty: diff.value || undefined })
  items.value = r.data?.items || []
  rewardedToday.value = Number(r.data?.rewardedToday || 0)
  dailyLimit.value = Number(r.data?.dailyLimit || 3)
  idx.value = Math.max(0, items.value.findIndex(x => !x.done))
}

async function choose(op) {
  if (!cur.value || cur.value.done) return
  if (!getToken()) {
    showToast('请先登录后答题领掼豆')
    return router.push({ path: '/login', query: { redirect: route.fullPath } })
  }
  busy.value = true
  try {
    const r = await post(`/app/kb/quizzes/${cur.value.id}/submit`, { chosen: op })
    const d = r.data || {}
    Object.assign(cur.value, { done: true, chosen: op, correct: !!d.correct, answer: d.answer, explanation: d.explanation, beansAwarded: d.beansAwarded || 0 })
    rewardedToday.value = Number(d.rewardedToday || rewardedToday.value)
    if (d.beansAwarded > 0) showSuccessToast(`回答正确！+${d.beansAwarded} 掼豆`)
    else showToast(d.tip || (d.correct ? '回答正确' : '回答错误'))
  } finally { busy.value = false }
}

onMounted(load)
</script>

<style scoped>
.qz-banner {
  margin: 10px 14px; padding: 15px 16px; border-radius: 16px; color: #fff;
  background: linear-gradient(135deg, #d97706, #b91c1c);
  display: flex; align-items: center; justify-content: space-between;
}
.qb-t { font-size: 17px; font-weight: 800; }
.qb-s { font-size: 12px; opacity: .92; margin-top: 3px; }
.diff-bar { display: flex; gap: 8px; padding: 0 14px 10px; }
.diff-bar span { padding: 4px 12px; border-radius: 99px; font-size: 12.5px; background: var(--ios-card); color: var(--ios-text-2); border: .5px solid var(--ios-sep); }
.diff-bar .on { background: #c81e1e; color: #fff; font-weight: 700; border-color: #c81e1e; }
.q-meta { display: flex; align-items: center; gap: 6px; margin-bottom: 12px; }
.q-bean { font-size: 11px; font-weight: 700; color: #b45309; background: #fef3c7; padding: 2px 7px; border-radius: 99px; }
.q-idx { margin-left: auto; font-size: 12px; color: var(--ios-text-3); font-variant-numeric: tabular-nums; }
.q-stem { font-size: 16.5px; font-weight: 700; line-height: 1.5; margin-bottom: 14px; }
.opts { display: flex; flex-direction: column; gap: 9px; }
.opt {
  text-align: left; display: flex; align-items: flex-start; gap: 10px; padding: 12px; border-radius: 12px;
  border: 1px solid var(--ios-sep); background: var(--ios-fill); color: var(--ios-text); font-size: 14px; cursor: pointer;
}
.op-k { width: 24px; height: 24px; border-radius: 50%; background: var(--ios-card); font-weight: 800; font-size: 12.5px; display: inline-flex; align-items: center; justify-content: center; flex-shrink: 0; }
.opt.right { background: rgba(22,163,74,.14); border-color: #16a34a; color: #166534; }
.opt.right .op-k { background: #16a34a; color: #fff; }
.opt.wrong { background: rgba(220,38,38,.12); border-color: #dc2626; color: #991b1b; }
.opt.wrong .op-k { background: #dc2626; color: #fff; }
.exp-box { margin-top: 14px; padding: 12px; border-radius: 12px; font-size: 13px; line-height: 1.6; }
.exp-box.ok { background: rgba(22,163,74,.09); }
.exp-box.err { background: rgba(220,38,38,.08); }
.exp-hd { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.got-b { font-size: 11px; background: #fef3c7; color: #b45309; padding: 1px 7px; border-radius: 99px; font-weight: 700; }
.exp-box p { margin: 0; color: var(--ios-text-2); }
.exp-link { margin-top: 6px; font-size: 12px; color: #c81e1e; font-weight: 600; cursor: pointer; }
.q-nav { display: flex; justify-content: space-between; margin-top: 16px; }
.dots { display: flex; flex-wrap: wrap; gap: 7px; }
.dot { width: 30px; height: 30px; border-radius: 8px; background: var(--ios-fill); font-size: 12px; font-weight: 700; display: inline-flex; align-items: center; justify-content: center; color: var(--ios-text-2); cursor: pointer; }
.dot.on { border: 2px solid #c81e1e; color: #c81e1e; }
.dot.ok { background: #dcfce7; color: #15803d; }
.dot.err { background: #fee2e2; color: #b91c1c; }
</style>
