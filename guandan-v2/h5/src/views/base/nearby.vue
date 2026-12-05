<template>
  <div class="page no-tab">
    <NavBar title="附近发现">
      <template #right>
        <span class="nav-act" @click="viewMode = viewMode === 'list' ? 'radar' : 'list'">
          {{ viewMode === 'list' ? '坐标图' : '列表' }}
        </span>
      </template>
    </NavBar>

    <div class="card card-pad loc-bar" style="margin-top:12px">
      <div class="loc-info">
        <van-icon name="location" color="var(--ios-red)" size="18" />
        <div class="ellipsis">
          <b v-if="hasLoc">已按当前位置排序</b>
          <b v-else>{{ city ? `当前城市：${city}` : '全部合作城市（未开启定位）' }}</b>
          <div class="footnote">{{ locTip }}</div>
        </div>
      </div>
      <van-button size="small" round plain type="primary" @click="showPrivacy = true">{{ hasLoc ? '重新定位' : '开启定位' }}</van-button>
    </div>

    <div class="chips-row">
      <template v-if="hasLoc">
        <span v-for="r in radii" :key="r.v" class="chip" :class="{ red: radiusKm === r.v }" @click="radiusKm = r.v; load()">{{ r.l }}</span>
      </template>
      <template v-else>
        <span class="chip" :class="{ red: city === '' }" @click="city = ''; load()">全部城市</span>
        <span v-for="c in cities" :key="c" class="chip" :class="{ red: city === c }" @click="city = c; load()">{{ c }}</span>
      </template>
    </div>

    <div v-if="viewMode === 'radar'" class="card card-pad radar-card">
      <div class="caption" style="margin-bottom:8px">相对位置雷达图（点击气泡进入基地详情）</div>
      <div class="radar">
        <div class="ring r1" /><div class="ring r2" /><div class="ring r3" />
        <div class="me-dot"><span>我</span></div>
        <div v-for="(pt, i) in radarPoints" :key="pt.id" class="pin" :style="{ left: pt.x + '%', top: pt.y + '%' }" @click="$router.push('/base/' + pt.id)">
          <span class="p-dot">{{ i + 1 }}</span>
          <span class="p-lbl">{{ pt.short }}<i v-if="pt.distance != null"> {{ pt.distance }}km</i></span>
        </div>
      </div>
    </div>

    <van-pull-refresh v-model="refreshing" @refresh="load">
      <div class="section-title">附近合作基地（{{ bases.length }}）</div>
      <div v-if="bases.length" class="card">
        <div v-for="(b, idx) in bases" :key="b.id" class="base-row" @click="$router.push('/base/' + b.id)">
          <img :src="b.cover" class="bimg" />
          <div class="main">
            <div class="bt">
              <span class="idx">{{ idx + 1 }}</span>
              <span class="ellipsis">{{ b.name }}</span>
              <span v-if="b.distance != null" class="dist">{{ b.distance < 0.5 ? '很近' : b.distance + 'km' }}</span>
            </div>
            <div class="caption ellipsis">{{ b.city }} · {{ b.address }}</div>
            <div class="footnote">{{ b.tableCount }} 张牌桌 · {{ b.businessHours }}</div>
          </div>
          <van-icon name="arrow" color="var(--ios-text-3)" />
        </div>
      </div>
      <van-empty v-else image-size="70" description="当前范围暂无合作基地，请切换城市或扩大半径" />

      <div class="section-title">附近招募中约局（{{ matches.length }}）</div>
      <div v-if="matches.length" class="card">
        <div v-for="m in matches" :key="m.id" class="m-row" @click="$router.push('/match/' + m.id)">
          <div class="main">
            <div class="bt">
              <span class="ellipsis">{{ m.title }}</span>
              <span class="chip red" style="margin-left:auto;flex-shrink:0">差 {{ m.maxPlayers - m.joinedCount }} 人</span>
            </div>
            <div class="caption">{{ friendlyTime(m.startTime) }} · {{ m.baseName }}<template v-if="m.distance != null"> · {{ m.distance }}km</template></div>
          </div>
        </div>
      </div>
      <van-empty v-else image-size="64" description="当前范围暂无招募中约局" />
    </van-pull-refresh>

    <!-- 定位隐私授权引导弹窗（合规前置说明） -->
    <van-dialog
      v-model:show="showPrivacy"
      title="位置信息使用说明"
      show-cancel-button
      confirm-button-text="同意并获取定位"
      cancel-button-text="暂不授权，按城市浏览"
      @confirm="requestGeo"
      @cancel="fallbackCity"
    >
      <div class="priv-body">
        <p>为向您按距离推荐附近的合作掼蛋基地与招募中约局，我们需要单次获取您的粗略地理位置（经纬度）。</p>
        <p class="footnote">· 仅用于本次距离计算与排序，不会在后台持续采集或上传您的行踪轨迹。<br />· 您也可拒绝授权，改用手动切换城市浏览全部基地。</p>
      </div>
    </van-dialog>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { showToast } from 'vant'
import { get } from '@/api/request'
import { friendlyTime } from '@/utils'
import NavBar from '@/components/NavBar.vue'

const radii = [{ l: '5km 内', v: 5 }, { l: '20km 内', v: 20 }, { l: '50km 内', v: 50 }, { l: '全城', v: 999 }]
const viewMode = ref('list')
const showPrivacy = ref(false)
const hasLoc = ref(false)
const coords = ref(null)
const city = ref('')
const cities = ref(['南京', '苏州', '上海', '杭州', '合肥'])
const radiusKm = ref(20)
const bases = ref([])
const matches = ref([])
const refreshing = ref(false)
const locTip = ref('支持隐私授权定位或手动按城市切换')

async function load() {
  try {
    const params = hasLoc.value && coords.value
      ? { lat: coords.value.lat, lng: coords.value.lng, radiusKm: radiusKm.value }
      : { city: city.value || undefined }
    const r = await get('/app/v25/nearby', params)
    hasLoc.value = !!r.data.hasLocation
    if (r.data.cities?.length) cities.value = r.data.cities
    bases.value = r.data.bases || []
    matches.value = r.data.matches || []
  } finally { refreshing.value = false }
}

function requestGeo() {
  localStorage.setItem('gd_lbs_asked', '1')
  if (!navigator.geolocation) {
    locTip.value = '当前浏览器不支持定位，已降级为城市浏览'
    return fallbackCity()
  }
  locTip.value = '正在获取位置…'
  navigator.geolocation.getCurrentPosition(
    p => {
      coords.value = { lat: Number(p.coords.latitude.toFixed(5)), lng: Number(p.coords.longitude.toFixed(5)) }
      hasLoc.value = true
      locTip.value = `坐标 ${coords.value.lat}, ${coords.value.lng}`
      load()
    },
    () => {
      // 浏览器拒绝或 HTTP 非安全上下文时优雅降级为城市筛选
      showToast('未获取到系统定位，已自动切换为按城市浏览')
      fallbackCity()
    },
    { timeout: 4000, maximumAge: 300000 }
  )
}

function fallbackCity() {
  localStorage.setItem('gd_lbs_asked', '1')
  hasLoc.value = false
  coords.value = null
  if (!city.value) city.value = '南京'
  locTip.value = '已按所选城市降级展示，可随时点击右侧授权定位'
  load()
}

const radarPoints = computed(() => {
  const list = bases.value.slice(0, 8)
  return list.map((b, i) => {
    const angle = (i / Math.max(1, list.length)) * Math.PI * 2 - Math.PI / 4
    const ratio = b.distance != null ? Math.min(0.82, 0.24 + (b.distance / Math.max(radiusKm.value, 10)) * 0.58) : (0.35 + (i % 3) * 0.18)
    return {
      id: b.id,
      distance: b.distance,
      short: (b.name || '').slice(0, 5),
      x: Math.round(50 + Math.cos(angle) * ratio * 42),
      y: Math.round(50 + Math.sin(angle) * ratio * 40)
    }
  })
})

onMounted(() => {
  load()
  if (!localStorage.getItem('gd_lbs_asked')) showPrivacy.value = true
})
</script>
<style scoped>
.nav-act { font-size: 14px; font-weight: 600; color: var(--ios-red); }
.loc-bar { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.loc-info { display: flex; align-items: center; gap: 8px; flex: 1; min-width: 0; }
.chips-row { display: flex; gap: 8px; overflow-x: auto; padding: 0 16px 8px; scrollbar-width: none; }
.chips-row::-webkit-scrollbar { display: none; }
.chips-row .chip { flex-shrink: 0; padding: 5px 12px; border-radius: 16px; }
.base-row, .m-row { display: flex; align-items: center; gap: 12px; padding: 12px 16px; position: relative; }
.base-row + .base-row::before { content: ''; position: absolute; top: 0; left: 88px; right: 0; border-top: .5px solid var(--ios-sep); }
.m-row + .m-row::before { content: ''; position: absolute; top: 0; left: 16px; right: 0; border-top: .5px solid var(--ios-sep); }
.bimg { width: 60px; height: 60px; border-radius: 12px; object-fit: cover; flex-shrink: 0; }
.main { flex: 1; min-width: 0; }
.bt { display: flex; align-items: center; gap: 6px; font-weight: 600; margin-bottom: 3px; }
.idx { width: 18px; height: 18px; border-radius: 5px; background: var(--ios-fill); font-size: 11px; display: inline-flex; align-items: center; justify-content: center; flex-shrink: 0; }
.dist { margin-left: auto; font-size: 12px; color: var(--ios-red); font-variant-numeric: tabular-nums; flex-shrink: 0; }
.radar {
  position: relative; height: 240px; border-radius: 14px; overflow: hidden;
  background: radial-gradient(circle, rgba(255,59,48,.1) 0%, var(--ios-fill) 75%);
}
.ring { position: absolute; left: 50%; top: 50%; transform: translate(-50%,-50%); border-radius: 50%; border: 1px dashed var(--ios-sep); }
.r1 { width: 70px; height: 70px; } .r2 { width: 145px; height: 145px; } .r3 { width: 220px; height: 220px; }
.me-dot {
  position: absolute; left: 50%; top: 50%; transform: translate(-50%,-50%);
  width: 28px; height: 28px; border-radius: 50%; background: var(--ios-blue); color: #fff;
  font-size: 12px; font-weight: 700; display: flex; align-items: center; justify-content: center;
  box-shadow: 0 0 0 6px rgba(0,122,255,.2);
}
.pin { position: absolute; transform: translate(-50%,-50%); display: flex; flex-direction: column; align-items: center; gap: 2px; cursor: pointer; }
.p-dot { width: 22px; height: 22px; border-radius: 50%; background: var(--ios-red); color: #fff; font-size: 11px; font-weight: 700; display: flex; align-items: center; justify-content: center; box-shadow: 0 3px 8px rgba(255,59,48,.35); }
.p-lbl { background: var(--ios-card); padding: 1px 6px; border-radius: 6px; font-size: 10px; white-space: nowrap; box-shadow: 0 2px 6px rgba(0,0,0,.1); }
.p-lbl i { font-style: normal; color: var(--ios-red); }
.priv-body { padding: 14px 20px 18px; font-size: 14px; line-height: 1.65; }
.priv-body p { margin: 0 0 8px; }
</style>
