<template>
  <div class="page no-tab kb-page">
    <NavBar title="权威知识库与宣传">
      <template #right>
        <van-icon name="chat-o" size="21" color="#c81e1e" @click="$router.push('/ai')" />
      </template>
    </NavBar>

    <!-- 顶部全文检索栏 -->
    <div class="search-wrap">
      <van-search v-model="kw" shape="round" placeholder="检索条款：迟到 / 贡错牌 / 逢人配 / 淮安积分 / 3W..." @search="doSearch" @clear="clearSearch" />
    </div>

    <!-- 全文切片检索结果模式 -->
    <template v-if="searching">
      <div class="sec-bar">
        <span>命中 <b>{{ hits.length }}</b> 条权威条款</span>
        <span class="link" @click="clearSearch">返回知识库</span>
      </div>
      <van-loading v-if="searchLoading" size="22" vertical style="padding:32px 0">正在全文检索...</van-loading>
      <div v-else-if="hits.length" class="hit-list">
        <div v-for="h in hits" :key="h.id" class="card card-pad hit" @click="$router.push(`/kb/doc/${h.docId}?chunk=${h.id}`)">
          <div class="hit-top">
            <span class="pk-tag" :class="h.rulePack">{{ PACK[h.rulePack] || '通用' }}</span>
            <b class="ellipsis">{{ h.docTitle }}</b>
            <small v-if="h.clauseNo">{{ h.clauseNo }}</small>
          </div>
          <div class="hit-t">{{ h.title }}</div>
          <div class="hit-c line3">{{ h.content }}</div>
        </div>
      </div>
      <div v-else class="card card-pad" style="text-align:center;padding:28px">
        <div class="footnote">未找到直接匹配条文，试试直接问 AI 助手？</div>
        <van-button round size="small" type="primary" color="#c81e1e" style="margin-top:10px" @click="$router.push({ path: '/ai', query: { q: kw } })">去问 AI：{{ kw }}</van-button>
      </div>
    </template>

    <!-- 默认：知识宣传与权威库首页 -->
    <template v-else>
      <!-- 宣传专题轮播 -->
      <van-swipe v-if="home.banners?.length" class="kb-swipe" :autoplay="4500" indicator-color="#fde68a">
        <van-swipe-item v-for="b in home.banners" :key="b.id" @click="openDoc(b)">
          <div class="sw-card">
            <span class="sw-badge">{{ b.docCode === 'SCYG-ABOUT-001' ? '官方平台简介' : (PACK[b.rulePack] || '权威专题') }}</span>
            <h3>{{ b.title }}</h3>
            <p class="line2">{{ b.summary }}</p>
            <div class="sw-ft">
              <span>{{ b.authorOrg }}</span>
              <b>立即阅读 ›</b>
            </div>
          </div>
        </van-swipe-item>
      </van-swipe>

      <!-- 4 大交互科普宣传工具 -->
      <div class="tool-grid">
        <div class="t-box ai" @click="$router.push('/ai')">
          <van-icon name="chat" size="22" />
          <b>AI 知识助手</b>
          <small>规则判罚秒答</small>
        </div>
        <div class="t-box quiz" @click="$router.push('/kb/quiz')">
          <van-icon name="award" size="22" />
          <b>每日一题</b>
          <small>答对领掼豆</small>
        </div>
        <div class="t-box ref" @click="openTools('hands')">
          <van-icon name="diamond" size="22" />
          <b>速查 & 算分</b>
          <small>牌型/判罚/4套分</small>
        </div>
        <div class="t-box about" @click="$router.push('/about')">
          <van-icon name="medal" size="22" />
          <b>平台简介</b>
          <small>山城约掼俱乐部</small>
        </div>
      </div>

      <!-- 知识库规模条 -->
      <div class="stat-strip">
        <span>📚 已收录 <b>{{ home.stats?.docCount || 0 }}</b> 篇权威文档</span>
        <span>🔍 <b>{{ home.stats?.chunkCount || 0 }}</b> 条条款切片</span>
        <span>📝 <b>{{ home.stats?.quizCount || 0 }}</b> 道题库</span>
      </div>

      <!-- 8 大分类网格 -->
      <div class="cat-scroll">
        <span class="c-pill" :class="{ on: catId === 0 }" @click="catId = 0">全部 ({{ home.docs?.length || 0 }})</span>
        <span v-for="c in home.categories || []" :key="c.id" class="c-pill" :class="{ on: catId === c.id }" @click="catId = c.id">
          {{ c.name }} ({{ c.docCount || 0 }})
        </span>
      </div>

      <!-- 口径切换 -->
      <div class="pack-bar">
        <span v-for="p in PACK_OPTS" :key="p.v" :class="{ on: rulePack === p.v }" @click="rulePack = p.v">{{ p.l }}</span>
      </div>

      <!-- 文档列表 -->
      <div class="doc-list">
        <div v-for="d in filteredDocs" :key="d.id" class="card card-pad doc-card" @click="openDoc(d)">
          <div class="dc-top">
            <span class="pk-tag" :class="d.rulePack">{{ PACK[d.rulePack] || '通用' }}</span>
            <span v-if="d.docCode === 'SCYG-ABOUT-001'" class="pk-tag official">官方简介</span>
            <span v-else-if="d.isFeatured" class="pk-tag feat">精选</span>
            <span class="dc-code">{{ d.docCode }}</span>
          </div>
          <div class="dc-title">{{ d.title }}</div>
          <div class="dc-sum line2">{{ d.summary }}</div>
          <div class="dc-ft">
            <span>{{ d.categoryName }}</span>
            <span>{{ d.chunkCount || 0 }} 条切片</span>
            <span><van-icon name="eye-o" /> {{ d.viewCount || 0 }}</span>
            <span><van-icon name="good-job-o" /> {{ d.likeCount || 0 }}</span>
          </div>
        </div>
        <van-empty v-if="!filteredDocs.length" description="该筛选下暂无文档" />
      </div>
    </template>

    <!-- 交互式速查工具弹窗：牌型阶梯 / 判罚双口径树 / 4套积分试算器 -->
    <van-popup v-model:show="toolShow" position="bottom" round closeable :style="{ height: '82vh', display: 'flex', flexDirection: 'column' }">
      <div class="pop-hd">掼蛋科普速查工具箱</div>
      <van-tabs v-model:active="toolTab" color="#c81e1e" title-active-color="#c81e1e">
        <van-tab title="牌型大小" name="hands" />
        <van-tab title="判罚双口径" name="penalty" />
        <van-tab title="4套算分器" name="calc" />
      </van-tabs>
      <div class="pop-body">
        <!-- 1. 牌型大小 -->
        <template v-if="toolTab === 'hands'">
          <div class="note-box">红心当前级牌（共 2 张）为<b>「逢人配」</b>，可配除大小王外任意牌；进贡时不可作为最大牌进贡。</div>
          <div class="sub-hd">炸弹大小阶梯（从大到小）</div>
          <div class="ladder">
            <div v-for="b in BOMBS" :key="b.n" class="lad-it">
              <span class="lad-rk">{{ b.r }}</span>
              <div><b>{{ b.n }}</b><small>{{ b.d }}</small></div>
            </div>
          </div>
          <div class="sub-hd">7 种基础牌型</div>
          <div class="base-hands">
            <div v-for="h in BASE_HANDS" :key="h.n" class="bh-it"><b>{{ h.n }}</b><span>{{ h.d }}</span></div>
          </div>
        </template>

        <!-- 2. 判罚双口径速查树 -->
        <template v-else-if="toolTab === 'penalty'">
          <div class="note-box">依据《全球权威掼蛋比赛规则（国标试行）》与《国际版统一判罚细则（39条）》整理；<b>单局累计 2 次任意违规直接判负</b>。</div>
          <div v-for="p in PEN_TREE" :key="p.s" class="pen-card">
            <div class="pc-t">{{ p.s }}</div>
            <div class="pc-row"><span class="pk-tag CN_STD">国标</span><span>{{ p.cn }}</span></div>
            <div class="pc-row"><span class="pk-tag INTL_2026">国际版</span><span>{{ p.intl }}</span></div>
          </div>
        </template>

        <!-- 3. 4套积分试算器 -->
        <template v-else>
          <div class="calc-pick">
            <div>
              <label>A 方终局级数</label>
              <select v-model="calc.a" @change="runCalc"><option v-for="l in LEVELS" :key="'a'+l" :value="l">{{ l }}</option></select>
            </div>
            <div>
              <label>B 方终局级数</label>
              <select v-model="calc.b" @change="runCalc"><option v-for="l in LEVELS" :key="'b'+l" :value="l">{{ l }}</option></select>
            </div>
            <div>
              <label>单局名次</label>
              <select v-model="calc.combo" @change="runCalc">
                <option value="12">双上(头+二)</option>
                <option value="13">单下(头+三)</option>
                <option value="14">头+末游</option>
              </select>
            </div>
          </div>
          <div v-if="calcRes" class="calc-cards">
            <div class="cc"><span>① 单局升级制</span><b>{{ calcRes.singleUpgrade?.label }}</b></div>
            <div class="cc"><span>② 轮次大分制 (2/1/0)</span><b>A {{ calcRes.roundBig?.pointA }} 分 : B {{ calcRes.roundBig?.pointB }} 分</b><small>级差分 A {{ calcRes.netA > 0 ? '+' + calcRes.netA : calcRes.netA }}</small></div>
            <div class="cc hi"><span>③ 淮安国标精细积分</span><b>A {{ calcRes.huaian?.totalA }} : B {{ calcRes.huaian?.totalB }}</b><small>A = {{ calcRes.huaian?.formulaA }} ｜ B = {{ calcRes.huaian?.formulaB }}</small></div>
            <div class="cc"><span>④ 民间简易个人分</span><b>头游 +3 · 二游 +1 · 三游 -1 · 末游 -3</b></div>
          </div>
        </template>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { get } from '@/api/request'
import NavBar from '@/components/NavBar.vue'

const PACK = { COMMON: '通用', CN_STD: '国标试行', INTL_2026: '国际版39条' }
const PACK_OPTS = [{ v: 'ALL', l: '全部口径' }, { v: 'CN_STD', l: '国标试行' }, { v: 'INTL_2026', l: '国际版39条' }, { v: 'COMMON', l: '通用/科普' }]
const LEVELS = ['2','3','4','5','6','7','8','9','10','J','Q','K','A','A+']
const BOMBS = [
  { r: '1', n: '天王炸（四王）', d: '2大王 + 2小王，全场最大无牌可压' },
  { r: '2', n: '10 张炸弹', d: '8张同点 + 2张红心逢人配' },
  { r: '3', n: '6 ~ 9 张普通炸弹', d: '张数多者大；同张数比点数（级牌最大）' },
  { r: '4', n: '同花顺（5张）', d: '★ 大于 5 张普通炸弹，小于 6 张普通炸弹' },
  { r: '5', n: '5 张炸弹', d: '压一切基础牌型与 4 张炸弹' },
  { r: '6', n: '4 张炸弹', d: '压一切基础牌型' }
]
const BASE_HANDS = [
  { n: '单张', d: '大王 > 小王 > 级牌 > A > K > … > 2' },
  { n: '对子', d: '2张同点牌（双大/小王也可成对）' },
  { n: '三同张', d: '3张同点牌' },
  { n: '三带二(夯)', d: '三同张+任意一对，只比三同张大小' },
  { n: '顺子', d: '固定 5 张连续单牌（A2345最小，10JQKA最大）' },
  { n: '三连对(木板)', d: '3组连续对子共6张（如 33-44-55）' },
  { n: '二连三(钢板)', d: '2组连续三同张共6张（如 777-888）' }
]
const PEN_TREE = [
  { s: '迟到 5~10 分钟（⚠️口径差异）', cn: '非违规方升 2 级（从 4 打起）', intl: '第11条：非违规方升 3 级（从 5 打起）；超10分判弃权' },
  { s: '贡错牌', cn: '未开打退回重贡并警示；已开打按严重违规处理', intl: '未跟牌退回重贡记违规；已跟牌直接判双下/判负' },
  { s: '漏报牌 / 误报牌', cn: '剩 ≤10 张须按规程准确报牌，违者记罚', intl: '主动报牌制：先出牌后报或虚报记违规，累计2次判负' },
  { s: '越序出牌 / 表态', cn: '收回违规牌并受出牌限制，裁判按损害判罚', intl: '收回并警告/记违规1次，严重影响牌局直接判负' },
  { s: '多牌 / 少牌', cn: '未出牌前重发；已出牌后发现按规程判负或扣级', intl: '首轮未出可核对重发；开打后责任方直接判负' },
  { s: '藏牌 / 眼神手势非法传讯', cn: '警告至取消单局/整场资格', intl: '从严判负，情节恶劣取消资格并入黑名单禁赛' },
  { s: '成绩更正与申诉时限', cn: '当轮成绩公示后 30 分钟内书面提出', intl: '30 分钟内提交，双人赛须双方确认，仲裁委裁决' }
]

const router = useRouter()
const home = ref({ categories: [], banners: [], docs: [], stats: {} })
const catId = ref(0), rulePack = ref('ALL')
const kw = ref(''), searching = ref(false), searchLoading = ref(false), hits = ref([])
const toolShow = ref(false), toolTab = ref('hands')
const calc = reactive({ a: 'A+', b: '8', combo: '12' }), calcRes = ref(null)

const filteredDocs = computed(() => (home.value.docs || []).filter(d => {
  if (catId.value > 0 && d.categoryId !== catId.value) return false
  if (rulePack.value !== 'ALL' && d.rulePack !== rulePack.value) return false
  return true
}))

function openDoc(d) {
  if (d.docCode === 'SCYG-ABOUT-001') router.push('/about')
  else router.push('/kb/doc/' + d.id)
}
async function doSearch() {
  if (!kw.value.trim()) { clearSearch(); return }
  searching.value = true; searchLoading.value = true
  try {
    hits.value = (await get('/app/kb/search', { q: kw.value.trim(), rulePack: rulePack.value, limit: 15 })).data || []
  } finally { searchLoading.value = false }
}
function clearSearch() { kw.value = ''; searching.value = false; hits.value = [] }
function openTools(tab) { toolTab.value = tab; toolShow.value = true; if (!calcRes.value) runCalc() }
async function runCalc() { calcRes.value = (await get('/app/kb/calc-score', { levelA: calc.a, levelB: calc.b, combo: calc.combo })).data }

onMounted(async () => {
  home.value = (await get('/app/kb/home')).data || home.value
})
</script>

<style scoped>
.search-wrap :deep(.van-search) { background: transparent; padding: 8px 14px 4px; }
.kb-swipe { margin: 6px 14px 12px; border-radius: 16px; overflow: hidden; }
.sw-card {
  padding: 18px 18px 26px; color: #fef3c7; min-height: 138px; display: flex; flex-direction: column;
  background: linear-gradient(130deg, #991b1b 0%, #c81e1e 52%, #7c2d12 100%);
}
.sw-badge { align-self: flex-start; font-size: 10.5px; font-weight: 700; padding: 2px 8px; border-radius: 99px; background: rgba(253,230,138,.22); color: #fde68a; }
.sw-card h3 { margin: 8px 0 5px; font-size: 17px; font-weight: 800; color: #fff; line-height: 1.3; }
.sw-card p { margin: 0; font-size: 12px; opacity: .9; line-height: 1.45; }
.sw-ft { margin-top: auto; padding-top: 10px; display: flex; justify-content: space-between; font-size: 11.5px; color: #fde68a; }
.line2 { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.line3 { display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }

.tool-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; padding: 0 14px 10px; }
.t-box {
  border-radius: 14px; padding: 11px 6px; color: #fff; text-align: center;
  display: flex; flex-direction: column; align-items: center; gap: 3px; cursor: pointer;
  box-shadow: 0 6px 14px rgba(15, 23, 42, .12);
}
.t-box b { font-size: 12.5px; font-weight: 800; }
.t-box small { font-size: 10px; opacity: .88; }
.t-box.ai { background: linear-gradient(135deg, #4f46e5, #2563eb); }
.t-box.quiz { background: linear-gradient(135deg, #f59e0b, #d97706); }
.t-box.ref { background: linear-gradient(135deg, #10b981, #047857); }
.t-box.about { background: linear-gradient(135deg, #dc2626, #991b1b); }

.stat-strip {
  margin: 0 14px 10px; padding: 8px 12px; border-radius: 10px; background: var(--ios-card);
  display: flex; justify-content: space-around; font-size: 11.5px; color: var(--ios-text-2);
}
.stat-strip b { color: #c81e1e; }
.cat-scroll { display: flex; gap: 7px; padding: 0 14px 8px; overflow-x: auto; scrollbar-width: none; }
.c-pill { flex-shrink: 0; padding: 5px 12px; border-radius: 99px; font-size: 12.5px; background: var(--ios-card); color: var(--ios-text-2); border: .5px solid var(--ios-sep); }
.c-pill.on { background: #c81e1e; color: #fff; font-weight: 700; border-color: #c81e1e; }
.pack-bar { display: flex; gap: 14px; padding: 2px 18px 10px; font-size: 12px; color: var(--ios-text-3); }
.pack-bar .on { color: #c81e1e; font-weight: 700; }

.doc-list { padding-bottom: 28px; }
.doc-card { display: flex; flex-direction: column; gap: 6px; }
.dc-top, .hit-top { display: flex; align-items: center; gap: 6px; font-size: 11px; }
.dc-code { margin-left: auto; color: var(--ios-text-3); font-family: monospace; }
.pk-tag { padding: 1px 6px; border-radius: 4px; font-size: 10.5px; font-weight: 700; flex-shrink: 0; background: #e2e8f0; color: #334155; }
.pk-tag.CN_STD { background: #dbeafe; color: #1d4ed8; }
.pk-tag.INTL_2026 { background: #fef3c7; color: #b45309; }
.pk-tag.official { background: #fee2e2; color: #b91c1c; }
.pk-tag.feat { background: #dcfce7; color: #15803d; }
.dc-title { font-size: 15.5px; font-weight: 700; line-height: 1.35; }
.dc-sum { font-size: 12.5px; color: var(--ios-text-2); line-height: 1.5; }
.dc-ft { display: flex; gap: 12px; font-size: 11.5px; color: var(--ios-text-3); margin-top: 2px; }

.sec-bar { display: flex; justify-content: space-between; padding: 6px 18px 8px; font-size: 13px; color: var(--ios-text-2); }
.sec-bar .link { color: #c81e1e; font-weight: 600; }
.hit-t { font-size: 14px; font-weight: 700; margin: 5px 0 3px; }
.hit-c { font-size: 12.5px; color: var(--ios-text-2); line-height: 1.55; }

.pop-hd { text-align: center; font-weight: 800; font-size: 16px; padding: 14px 16px 6px; }
.pop-body { flex: 1; overflow-y: auto; padding: 12px 14px 28px; }
.note-box { background: #fef3c7; color: #78350f; font-size: 12px; line-height: 1.55; padding: 8px 12px; border-radius: 10px; margin-bottom: 12px; }
.sub-hd { font-size: 13.5px; font-weight: 800; margin: 10px 0 8px; }
.ladder { display: flex; flex-direction: column; gap: 7px; }
.lad-it { display: flex; align-items: center; gap: 10px; background: var(--ios-fill); padding: 8px 12px; border-radius: 10px; }
.lad-rk { width: 22px; height: 22px; border-radius: 6px; background: #c81e1e; color: #fff; font-size: 12px; font-weight: 800; display: inline-flex; align-items: center; justify-content: center; flex-shrink: 0; }
.lad-it b { display: block; font-size: 13.5px; } .lad-it small { font-size: 11.5px; color: var(--ios-text-2); }
.base-hands { display: flex; flex-direction: column; gap: 6px; }
.bh-it { display: flex; justify-content: space-between; gap: 8px; font-size: 12.5px; padding: 7px 10px; border-bottom: .5px solid var(--ios-sep); }
.bh-it span { color: var(--ios-text-2); text-align: right; }
.pen-card { background: var(--ios-fill); border-radius: 12px; padding: 10px 12px; margin-bottom: 9px; }
.pc-t { font-size: 13.5px; font-weight: 800; margin-bottom: 6px; }
.pc-row { display: flex; align-items: flex-start; gap: 6px; font-size: 12px; line-height: 1.5; margin-top: 4px; color: var(--ios-text-2); }
.calc-pick { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; margin-bottom: 12px; }
.calc-pick label { display: block; font-size: 11.5px; color: var(--ios-text-2); margin-bottom: 4px; }
.calc-pick select { width: 100%; height: 36px; border-radius: 9px; border: 1px solid var(--ios-sep); background: var(--ios-card); color: var(--ios-text); padding: 0 8px; font-weight: 700; }
.calc-cards { display: flex; flex-direction: column; gap: 10px; }
.cc { background: var(--ios-fill); border-radius: 12px; padding: 12px 14px; display: flex; flex-direction: column; gap: 4px; }
.cc.hi { background: rgba(200, 30, 30, .09); border: 1px solid rgba(200, 30, 30, .3); }
.cc span { font-size: 11.5px; color: var(--ios-text-2); }
.cc b { font-size: 16px; color: #b91c1c; }
.cc small { font-size: 11px; color: var(--ios-text-2); }
</style>
