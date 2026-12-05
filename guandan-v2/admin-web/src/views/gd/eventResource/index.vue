<template>
  <CrudPage :config="config" />

  <el-dialog v-model="stage.visible" fullscreen :show-close="false" class="ceremony-dlg" append-to-body>
    <div v-if="stage.row" class="stage" :class="'th-' + (stage.row.bgTheme || 'crimson')">
      <div class="stage-top">
        <div class="brand">
          <img src="/logo.png" alt="山城约掼" class="brand-logo" />
          <span>山城约掼 · 赛事开幕式投屏</span>
        </div>
        <div class="stage-ops">
          <el-button size="small" plain @click="toggleFs">{{ isFs ? '退出浏览器全屏' : '全屏演示' }}</el-button>
          <el-button size="small" type="danger" @click="closeStage">关闭</el-button>
        </div>
      </div>

      <div class="stage-body">
        <div v-if="isFlag(stage.row)" class="flag-box" aria-label="五星红旗示意">
          <svg viewBox="0 0 30 20" class="flag-svg">
            <rect width="30" height="20" fill="#de2910" />
            <g fill="#ffde00">
              <polygon points="5,2 5.9,4.7 8.8,4.7 6.45,6.4 7.35,9.1 5,7.4 2.65,9.1 3.55,6.4 1.2,4.7 4.1,4.7" />
              <circle cx="10" cy="2" r="0.72" />
              <circle cx="12" cy="4" r="0.72" />
              <circle cx="12" cy="7" r="0.72" />
              <circle cx="10" cy="9" r="0.72" />
            </g>
          </svg>
        </div>
        <h1 class="stage-title">{{ stage.row.name }}</h1>
        <p v-if="stage.row.subtitle" class="stage-sub">{{ stage.row.subtitle }}</p>

        <div v-if="stage.row.resType === 4 && stage.qr" class="qr-wrap">
          <img :src="stage.qr" alt="扫码投屏" />
          <span>{{ stage.row.mediaUrl || h5Home }}</span>
        </div>
        <div v-else-if="stage.row.resType === 2 && stage.row.mediaUrl" class="media-wrap">
          <audio :src="stage.row.mediaUrl" controls style="width:460px" />
        </div>
        <div v-else-if="stage.row.resType === 3 && stage.row.mediaUrl" class="media-wrap">
          <video :src="stage.row.mediaUrl" controls style="max-width:78vw;max-height:52vh;border-radius:12px" />
        </div>

        <div v-if="stage.row.content" class="stage-text">{{ stage.row.content }}</div>
      </div>

      <div class="stage-foot">以牌会友 · 文明竞技 · 山城约掼专业赛事系统</div>
    </div>
  </el-dialog>
</template>

<script setup>
import { reactive, ref } from 'vue'
import QRCode from 'qrcode'
import CrudPage from '@/components/CrudPage.vue'

const h5Home = import.meta.env.VITE_H5_BASE || (location.port === '5173' ? location.origin.replace(':5173', ':5174') + '/h5/' : location.origin + '/h5/')
const RES_OPTS = [
  { label: '投屏图文', value: 1 },
  { label: '音频素材', value: 2 },
  { label: '视频素材', value: 3 },
  { label: '二维码', value: 4 }
]
const THEME_OPTS = [
  { label: '盛典绯红（crimson）', value: 'crimson' },
  { label: '黑金尊享（obsidian）', value: 'obsidian' },
  { label: '礼赞鎏金（gold）', value: 'gold' },
  { label: '深蓝正式（navy）', value: 'navy' }
]
const stage = reactive({ visible: false, row: null, qr: '' })
const isFs = ref(false)

function isFlag(r) {
  return r?.name && (r.name.includes('国旗') || r.name.includes('升旗'))
}
async function openStage(r) {
  stage.row = r
  stage.qr = ''
  if (r.resType === 4) {
    const target = r.mediaUrl && r.mediaUrl.startsWith('http') ? r.mediaUrl : `${h5Home}#${r.mediaUrl || '/'}`
    stage.qr = await QRCode.toDataURL(target, { width: 320, margin: 2 })
  }
  stage.visible = true
}
function toggleFs() {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen?.().then(() => { isFs.value = true }).catch(() => {})
  } else {
    document.exitFullscreen?.().then(() => { isFs.value = false }).catch(() => {})
  }
}
function closeStage() {
  if (document.fullscreenElement) document.exitFullscreen?.().catch(() => {})
  isFs.value = false
  stage.visible = false
}

const config = {
  title: '开幕式资源', api: '/admin/gd/eventResource', perm: 'gd:eventResource', nameField: 'name', formWidth: '780px',
  help: '统一沉淀赛事开幕式与现场投屏素材：国旗展示、国歌音频、运动员/裁判员宣誓词、竞赛规则要点、安全文明承诺书与现场扫码二维码。支持在后台一键全屏投屏，也同步展示在 H5 四模式赛事大屏的「开幕式」页签中。',
  search: [
    { prop: 'name', label: '资源名称' },
    { prop: 'resType', label: '类型', type: 'select', options: RES_OPTS },
    { prop: 'status', label: '状态', type: 'dict', dict: 'sys_normal_disable' }
  ],
  columns: [
    { prop: 'id', label: 'ID', minWidth: 60 },
    { prop: 'name', label: '资源名称', link: true, minWidth: 190 },
    { prop: 'resType', label: '类型', minWidth: 96, formatter: r => RES_OPTS.find(x => x.value === r.resType)?.label || '投屏图文' },
    { prop: 'subtitle', label: '副标题', minWidth: 200, showOverflowTooltip: true },
    { prop: 'bgTheme', label: '背景主题', minWidth: 100, formatter: r => ({ crimson: '盛典绯红', obsidian: '黑金尊享', gold: '礼赞鎏金', navy: '深蓝正式' }[r.bgTheme] || r.bgTheme || '盛典绯红') },
    { prop: 'sort', label: '排序', minWidth: 70 },
    { prop: 'status', label: '状态', dict: 'sys_normal_disable', minWidth: 80 }
  ],
  form: [
    { prop: 'name', label: '资源名称', required: true, maxlength: 80 },
    { prop: 'resType', label: '资源类型', type: 'select', options: RES_OPTS, required: true },
    { prop: 'subtitle', label: '副标题', maxlength: 160, span: 24, placeholder: '如：全体起立，面向国旗，奏唱中华人民共和国国歌' },
    { prop: 'bgTheme', label: '投屏主题', type: 'select', options: THEME_OPTS },
    { prop: 'sort', label: '排序', type: 'number', min: 0 },
    { prop: 'mediaUrl', label: '媒体/二维码链接', span: 24, placeholder: '音频/视频 URL，或二维码目标路径（如 /event 或完整 https://...）' },
    { prop: 'content', label: '投屏正文', type: 'textarea', rows: 8, span: 24, placeholder: '支持换行排版，大屏自动居中放大呈现' },
    { prop: 'status', label: '状态', type: 'radio', dict: 'sys_normal_disable' }
  ],
  defaults: { resType: 1, bgTheme: 'crimson', sort: 10, status: 0 },
  actions: [
    { label: '全屏投屏', click: openStage }
  ]
}
</script>

<style scoped>
:deep(.ceremony-dlg .el-dialog__header) { display: none; }
:deep(.ceremony-dlg .el-dialog__body) { padding: 0; height: 100vh; }
.stage { height: 100vh; display: flex; flex-direction: column; justify-content: space-between; color: #fff8e7; padding: 28px 48px; box-sizing: border-box; }
.th-crimson { background: radial-gradient(circle at 50% 25%, #b91c1c 0%, #7f1d1d 55%, #3b0a0a 100%); }
.th-obsidian { background: radial-gradient(circle at 50% 25%, #27272a 0%, #111114 60%, #050507 100%); }
.th-gold { background: radial-gradient(circle at 50% 25%, #92400e 0%, #5c2808 60%, #261004 100%); }
.th-navy { background: radial-gradient(circle at 50% 25%, #1e3a8a 0%, #0f172a 65%, #060b16 100%); }
.stage-top { display: flex; justify-content: space-between; align-items: center; }
.brand { display: flex; align-items: center; gap: 12px; font-size: 16px; font-weight: 600; color: #fde68a; letter-spacing: 1px; }
.brand-logo { width: 34px; height: 34px; border-radius: 8px; }
.stage-ops { display: flex; gap: 10px; }
.stage-body { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; text-align: center; max-width: 1120px; margin: 0 auto; gap: 18px; overflow: auto; }
.flag-box { box-shadow: 0 18px 48px rgba(0, 0, 0, .45); border: 2px solid rgba(253, 230, 138, .65); border-radius: 6px; overflow: hidden; }
.flag-svg { width: 420px; height: 280px; display: block; }
.stage-title { margin: 0; font-size: 52px; font-weight: 800; letter-spacing: 4px; color: #fef3c7; text-shadow: 0 4px 18px rgba(0, 0, 0, .35); font-family: "STKaiti", "KaiTi", "Songti SC", serif; }
.stage-sub { margin: 0; font-size: 22px; color: #fde68a; opacity: .92; letter-spacing: 1px; }
.stage-text { margin-top: 8px; font-size: 28px; line-height: 1.9; white-space: pre-wrap; text-align: left; background: rgba(0, 0, 0, .24); border: 1px solid rgba(253, 230, 138, .3); border-radius: 16px; padding: 28px 40px; max-height: 54vh; overflow: auto; font-family: "Songti SC", "SimSun", serif; }
.qr-wrap { background: #fff; padding: 18px; border-radius: 16px; display: flex; flex-direction: column; align-items: center; gap: 8px; box-shadow: 0 18px 48px rgba(0, 0, 0, .45); }
.qr-wrap img { width: 280px; height: 280px; }
.qr-wrap span { color: #334155; font-size: 13px; }
.media-wrap { margin: 8px 0; }
.stage-foot { text-align: center; font-size: 14px; color: rgba(253, 230, 138, .72); letter-spacing: 3px; }
</style>
