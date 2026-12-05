<template>
  <div class="page no-tab">
    <NavBar title="发布新帖" />
    <div class="card card-pad" style="margin-top:12px">
      <div class="lbl">选择专区</div>
      <div class="z-pills">
        <span v-for="z in zones" :key="z.id" class="zp" :class="{ on: form.zoneId === z.id, dim: z.postMode === 1 && z.myRole < 1 }" @click="pickZone(z)">
          {{ z.name }}<em v-if="!z.joined">(未加)</em>
        </span>
      </div>
      <div v-if="curZone && curZone.needJoinPost === 1 && !curZone.joined" class="join-bar">
        <span>发帖前需先加入「{{ curZone.name }}」</span>
        <van-button size="mini" round type="primary" color="#c81e1e" @click="joinCur">一键加入</van-button>
      </div>
    </div>

    <van-cell-group inset>
      <van-field v-model="form.title" label="标题" placeholder="清晰概括主题（2~120字）" maxlength="120" required />
      <van-field v-model="form.content" type="textarea" rows="8" autosize placeholder="分享牌局复盘、规则疑问、赛事见闻或找搭子需求…" maxlength="4000" show-word-limit />
      <van-field v-model="form.tags" label="标签" placeholder="选填，逗号分隔如：3W原则,找搭子" maxlength="80" />
    </van-cell-group>

    <p class="footnote" style="margin:10px 20px;line-height:1.5">
      🛡️ 文明竞技提示：系统已开启敏感词实时过滤，严禁发布任何涉赌彩头、现金下注、外挂作弊及违法广告内容。
    </p>

    <div style="padding:12px 16px">
      <van-button block round type="primary" color="linear-gradient(135deg,#c81e1e,#991b1b)" :loading="saving" @click="submit">立即发布</van-button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import { get, post } from '@/api/request'
import NavBar from '@/components/NavBar.vue'

const route = useRoute(), router = useRouter()
const zones = ref([]), saving = ref(false)
const form = reactive({ zoneId: Number(route.query.zoneId || 0) || null, title: '', content: '', tags: '' })
const curZone = computed(() => zones.value.find(z => z.id === form.zoneId) || null)

function pickZone(z) {
  if (z.postMode === 1 && z.myRole < 1) return showToast('该专区仅限官方与版主发帖')
  form.zoneId = z.id
}
async function joinCur() {
  const r = await post(`/app/forum/zones/${curZone.value.id}/join`)
  showSuccessToast(r.msg); curZone.value.joined = true
}
async function submit() {
  if (!form.zoneId) return showToast('请选择专区')
  if (form.title.trim().length < 2) return showToast('标题至少 2 个字')
  if (form.content.trim().length < 4) return showToast('正文至少 4 个字')
  saving.value = true
  try {
    const r = await post('/app/forum/posts', { ...form })
    showSuccessToast('发布成功')
    router.replace('/forum/post/' + r.data.id)
  } finally { saving.value = false }
}
onMounted(async () => {
  zones.value = (await get('/app/forum/zones')).data || []
  if (!form.zoneId) {
    const first = zones.value.find(z => z.joined && (z.postMode === 0 || z.myRole >= 1)) || zones.value.find(z => z.postMode === 0)
    if (first) form.zoneId = first.id
  }
})
</script>

<style scoped>
.lbl { font-size: 13px; font-weight: 700; margin-bottom: 8px; }
.z-pills { display: flex; flex-wrap: wrap; gap: 7px; }
.zp { font-size: 12px; padding: 5px 11px; border-radius: 99px; background: var(--ios-fill); color: var(--ios-text-2); cursor: pointer; }
.zp.on { background: #c81e1e; color: #fff; font-weight: 700; }
.zp.dim { opacity: .45; }
.zp em { font-style: normal; font-size: 10px; opacity: .8; margin-left: 2px; }
.join-bar { margin-top: 10px; padding: 8px 10px; border-radius: 9px; background: #fef3c7; color: #92400e; font-size: 12px; display: flex; justify-content: space-between; align-items: center; }
</style>
