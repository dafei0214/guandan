<template>
  <div class="ai-wrap">
    <div class="gd-card kpi-bar">
      <div class="kpi"><b>{{ stats.totalAsks || 0 }}</b><span>累计提问</span></div>
      <div class="kpi"><b>{{ stats.todayAsks || 0 }}</b><span>今日提问</span></div>
      <div class="kpi ok"><b>{{ stats.likes || 0 }}</b><span>👍 点赞</span></div>
      <div class="kpi warn"><b>{{ stats.dislikes || 0 }}</b><span>👎 踩</span></div>
      <div class="kpi"><b>{{ stats.convertedFaqs || 0 }}</b><span>已转FAQ</span></div>
      <div class="kpi"><b>{{ stats.docCount || 0 }} / {{ stats.chunkCount || 0 }}</b><span>文档 / 切片</span></div>
      <div class="spacer" />
      <el-tag :type="stats.onlineReady ? 'success' : 'info'" effect="dark">
        {{ stats.onlineReady ? `在线大模型：${stats.model}` : '离线权威 RAG 模式（零成本）' }}
      </el-tag>
      <el-button v-if="hasPerm('gd:aiLog:config')" type="primary" size="small" icon="Setting" @click="openCfg">配置 AI 网关</el-button>
    </div>

    <div class="tbl-flex">
      <CrudPage ref="crud" :config="config" />
    </div>

    <!-- AI 网关可插拔配置弹窗 -->
    <el-dialog v-model="cfg.visible" title="掼蛋 AI 知识助手 · 网关与配额配置" width="680px" :close-on-click-modal="false" draggable>
      <el-form label-width="120px">
        <el-form-item label="运行模式">
          <el-radio-group v-model="cfg.form.provider">
            <el-radio value="local_rag">本地权威知识库 RAG（零成本/离线可用）</el-radio>
            <el-radio value="openai_compat">在线大模型 API（OpenAI 协议兼容，失败自动降级）</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="快捷预设">
          <el-button size="small" type="warning" plain @click="applyWorkBuddy">WorkBuddy 统一算力平台（推荐）</el-button>
          <span style="margin-left:8px;font-size:12px;color:#909399">自动透传 X-Session-ID 缓存路由与 Idempotency-Key 幂等键</span>
        </el-form-item>
        <el-form-item label="Base URL">
          <el-input v-model="cfg.form.baseUrl" placeholder="如 https://lys139.lianyishun.com/workbuddy/v1" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="10">
            <el-form-item label="主模型">
              <el-input v-model="cfg.form.model" placeholder="glm-5.3-flash / hy4-flash" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="备用模型" label-width="76px">
              <el-input v-model="cfg.form.fallbackModel" placeholder="503自动切换" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="上限" label-width="46px">
              <el-input-number v-model="cfg.form.maxTokens" :min="64" :max="8192" :step="64" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="cfg.testResult" label="探测结果">
          <el-alert :type="cfg.testResult.ok ? 'success' : 'warning'" :closable="false" show-icon
            :title="`${cfg.testResult.message}（${cfg.testResult.latencyMs || 0}ms${cfg.testResult.requestId ? ' · ReqID: ' + cfg.testResult.requestId : ''}）`"
            :description="cfg.testResult.replyPreview ? `回复预览：${cfg.testResult.replyPreview}` : (cfg.testResult.models?.length ? `可用模型：${cfg.testResult.models.join(', ')}` : '')" />
        </el-form-item>
        <el-form-item label="API Key">
          <el-input v-model="cfg.form.apiKey" type="password" show-password :placeholder="cfg.hasApiKey ? `已配置 (${cfg.masked})，留空则保持不变` : '留空自动使用本地 RAG 模式'" />
          <div v-if="cfg.hasApiKey" style="margin-top:4px">
            <el-button link type="danger" size="small" @click="cfg.form.apiKey = '__CLEAR__'">清空已保存密钥</el-button>
          </div>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="普通日配额" label-width="88px"><el-input-number v-model="cfg.form.dailyQuotaFree" :min="1" :max="999" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="会员日配额" label-width="88px"><el-input-number v-model="cfg.form.dailyQuotaVip" :min="1" :max="999" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="裁判日配额" label-width="88px"><el-input-number v-model="cfg.form.dailyQuotaRef" :min="1" :max="999" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="系统人设提示词">
          <el-input v-model="cfg.form.systemPrompt" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="cfg.testing" @click="testCfg">测试连通性</el-button>
        <el-button @click="cfg.visible = false">取消</el-button>
        <el-button type="primary" :loading="cfg.saving" @click="saveCfg">保存并生效</el-button>
      </template>
    </el-dialog>

    <!-- 一键转知识库 FAQ -->
    <el-dialog v-model="faq.visible" title="一键转存为知识库 FAQ（自动切片索引）" width="660px" :close-on-click-modal="false">
      <el-form label-width="88px">
        <el-form-item label="FAQ 标题"><el-input v-model="faq.title" maxlength="100" /></el-form-item>
        <el-form-item label="标准解答"><el-input v-model="faq.answer" type="textarea" :rows="8" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="faq.visible = false">取消</el-button>
        <el-button type="primary" :loading="faq.saving" @click="submitFaq">确认沉淀到知识库</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { get, post, put } from '@/api/request'
import { hasPerm } from '@/utils/perm'

const crud = ref()
const stats = ref({})
async function loadStats() { stats.value = (await get('/admin/gd/aiLog/stats')).data || {} }

const cfg = reactive({
  visible: false, saving: false, testing: false, testResult: null, hasApiKey: false, masked: '',
  form: { provider: 'local_rag', baseUrl: '', model: '', fallbackModel: 'hy4-flash', maxTokens: 768, apiKey: '', dailyQuotaFree: 15, dailyQuotaVip: 60, dailyQuotaRef: 120, systemPrompt: '' }
})
function applyWorkBuddy() {
  cfg.form.provider = 'openai_compat'
  cfg.form.baseUrl = 'https://lys139.lianyishun.com/workbuddy/v1'
  cfg.form.model = 'glm-5.3-flash'
  cfg.form.fallbackModel = 'hy4-flash'
  cfg.form.maxTokens = 768
  ElMessage.info('已填入 WorkBuddy 算力平台参数（API Key 保持安全存储，如未配置请手动粘贴）')
}
async function testCfg() {
  cfg.testing = true
  cfg.testResult = null
  try {
    const r = await post('/admin/gd/aiLog/test', {
      baseUrl: cfg.form.baseUrl, model: cfg.form.model, apiKey: cfg.form.apiKey, probeChat: true
    }, { timeout: 60000 })
    cfg.testResult = r.data
  } finally { cfg.testing = false }
}
async function openCfg() {
  const d = (await get('/admin/gd/aiLog/config')).data || {}
  cfg.hasApiKey = !!d.hasApiKey
  cfg.masked = d.apiKeyMasked || ''
  cfg.testResult = null
  Object.assign(cfg.form, {
    provider: d.provider || 'local_rag', baseUrl: d.baseUrl || '', model: d.model || '',
    fallbackModel: d.fallbackModel || 'hy4-flash', maxTokens: Number(d.maxTokens || 768), apiKey: '',
    dailyQuotaFree: Number(d.dailyQuotaFree || 15), dailyQuotaVip: Number(d.dailyQuotaVip || 60),
    dailyQuotaRef: Number(d.dailyQuotaRef || 120), systemPrompt: d.systemPrompt || ''
  })
  cfg.visible = true
}
async function saveCfg() {
  cfg.saving = true
  try {
    const r = await put('/admin/gd/aiLog/config', { ...cfg.form })
    ElMessage.success(r.msg || '已保存'); cfg.visible = false; loadStats()
  } finally { cfg.saving = false }
}

const faq = reactive({ visible: false, saving: false, id: null, title: '', answer: '' })
function openFaq(r) {
  Object.assign(faq, { visible: true, id: r.id, title: `FAQ：${(r.content || '').slice(0, 26)}`, answer: r.content || '' })
}
async function submitFaq() {
  faq.saving = true
  try {
    const r = await post(`/admin/gd/aiLog/${faq.id}/to-faq`, { title: faq.title, answer: faq.answer })
    ElMessage.success(r.msg || '已转存 FAQ'); faq.visible = false; crud.value?.load?.(); loadStats()
  } finally { faq.saving = false }
}

const config = {
  title: 'AI问答日志', api: '/admin/gd/aiLog', perm: 'gd:aiLog', noAdd: true, noEdit: true,
  help: '审计会员与 AI 知识助手的全部对话记录与 👍/👎 反馈；高价值或低分回答可点击「转FAQ」修正后一键沉淀进知识库并自动索引。',
  search: [
    { prop: 'role', label: '角色', type: 'select', options: [{ label: '用户提问', value: 'user' }, { label: 'AI回答', value: 'assistant' }] },
    { prop: 'feedback', label: '反馈', type: 'select', options: [{ label: '👍赞', value: 1 }, { label: '👎踩', value: -1 }, { label: '未评', value: 0 }] },
    { prop: 'content', label: '内容关键词' }
  ],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 58 },
    { prop: 'sessionId', label: '会话', minWidth: 62 },
    { prop: 'memberName', label: '会员', sortable: false, minWidth: 100 },
    { prop: 'role', label: '角色', minWidth: 80, formatter: r => r.role === 'user' ? '用户提问' : 'AI回答' },
    { prop: 'intent', label: '意图', minWidth: 78 },
    { prop: 'content', label: '消息内容', link: true, minWidth: 280, showOverflowTooltip: true },
    { prop: 'modelName', label: '模型', minWidth: 110 },
    { prop: 'latencyMs', label: '耗时', minWidth: 72, formatter: r => r.role === 'assistant' ? `${r.latencyMs || 0}ms` : '-' },
    { prop: 'feedback', label: '反馈', minWidth: 68, formatter: r => r.feedback === 1 ? '👍' : r.feedback === -1 ? '👎' : '-' },
    { prop: 'convertedFaqId', label: 'FAQ', minWidth: 72, formatter: r => r.convertedFaqId ? `#${r.convertedFaqId}` : '-' },
    { prop: 'createTime', label: '时间', minWidth: 152 }
  ],
  actions: [
    { label: '转FAQ', perm: 'gd:aiLog:edit', show: r => r.role === 'assistant' && !r.convertedFaqId, click: openFaq }
  ]
}
onMounted(loadStats)
</script>

<style scoped>
.ai-wrap { height: 100%; display: flex; flex-direction: column; gap: 10px; min-height: 0; }
.kpi-bar { display: flex; align-items: center; gap: 10px; padding: 10px 14px; flex-wrap: wrap; flex-shrink: 0; }
.kpi-bar .spacer { flex: 1; }
.kpi { background: var(--el-fill-color-light); border-radius: 8px; padding: 5px 14px; text-align: center; min-width: 78px; }
.kpi b { display: block; font-size: 17px; }
.kpi span { font-size: 11px; color: var(--gd-text-2); }
.kpi.ok b { color: #16a34a; }
.kpi.warn b { color: #dc2626; }
.tbl-flex { flex: 1; min-height: 0; }
</style>
