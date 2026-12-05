<template>
  <div class="page no-tab">
    <NavBar />
    <van-form @submit="submit">
      <van-cell-group inset title="约局信息" style="margin-top:8px">
        <van-field v-model="form.title" label="标题" placeholder="如：周末下午来一局" maxlength="30" :rules="[{ required: true, message: '请填写标题' }]" />
        <van-field :model-value="baseName" is-link readonly label="基地" placeholder="选择约局地点" @click="showBase = true" :rules="[{ required: true, message: '请选择基地' }]" />
        <van-field :model-value="timeText" is-link readonly label="开局时间" placeholder="选择时间" @click="showTime = true" :rules="[{ required: true, message: '请选择时间' }]" />
      </van-cell-group>
      <van-cell-group inset title="人数与要求">
        <van-cell title="人数上限" :label="'掼蛋标准 4 人一桌，' + form.maxPlayers / 4 + ' 桌'" />
        <div class="presets">
          <span v-for="p in [4, 8, 12]" :key="p" class="preset" :class="{ on: form.maxPlayers === p }" @click="form.maxPlayers = p">{{ p }} 人 · {{ p / 4 }} 桌</span>
        </div>
        <van-cell title="约局场景">
          <div class="presets" style="padding:0;justify-content:flex-end">
            <span v-for="s in [{k:2,n:'拼桌局'},{k:3,n:'饭闲局'},{k:1,n:'熟人局'}]" :key="s.k" class="preset" :class="{ on: form.matchScene === s.k }" @click="form.matchScene = s.k">{{ s.n }}</span>
          </div>
        </van-cell>
        <van-cell title="费用方式">
          <div class="presets" style="padding:0;justify-content:flex-end">
            <span v-for="f in [{k:1,n:'AA制'},{k:2,n:'我请客'},{k:3,n:'会员抵扣'}]" :key="f.k" class="preset" :class="{ on: form.feeSplitMode === f.k }" @click="form.feeSplitMode = f.k">{{ f.n }}</span>
          </div>
        </van-cell>
        <van-cell title="预计时长（小时）"><van-stepper v-model="form.duration" min="1" max="12" integer /></van-cell>
        <van-cell title="最低成局人数" label="开局前未满自动取消并推荐邻近局"><van-stepper v-model="form.minPlayers" min="2" :max="form.maxPlayers" integer /></van-cell>
        <van-cell title="GB-GP 最低等级(0不限)"><van-stepper v-model="form.minRank" min="0" max="18" integer /></van-cell>
        <van-cell title="GB-GP 最高等级(0不限)"><van-stepper v-model="form.maxRank" min="0" max="18" integer /></van-cell>
        <van-field :model-value="form.levelLimit ? RANKS[form.levelLimit] + '及以上' : '不限'" is-link readonly label="段位标签" @click="showRank = true" />
      </van-cell-group>
      <van-cell-group inset title="消息通知">
        <van-cell center title="满员时微信通知我" label="授权订阅消息，人满即推送提醒">
          <template #right-icon><van-switch v-model="form.subscribe" :active-value="1" :inactive-value="0" size="22" /></template>
        </van-cell>
      </van-cell-group>
      <van-cell-group inset title="说明">
        <van-field v-model="form.description" type="textarea" rows="3" maxlength="200" show-word-limit placeholder="写点什么，比如水平、风格、注意事项" />
      </van-cell-group>
      <p class="footnote" style="margin:10px 32px">发布即同意平台规则：仅限竞技娱乐，禁止涉及任何赌博、现金字眼，违规内容将被拦截。人满后将发送站内消息，并向已授权的参与者推送微信订阅消息。</p>
      <div class="bottom-bar"><van-button round block type="primary" size="large" native-type="submit" :loading="loading">发布约局</van-button></div>
    </van-form>
    <van-popup v-model:show="showBase" round position="bottom">
      <van-picker title="选择基地" :columns="bases" @confirm="onBase" @cancel="showBase = false" />
    </van-popup>
    <van-popup v-model:show="showTime" round position="bottom">
      <van-picker-group title="开局时间" :tabs="['日期', '时间']" @confirm="onTime" @cancel="showTime = false">
        <van-date-picker v-model="d" :min-date="minDate" :max-date="maxDate" />
        <van-time-picker v-model="t" :filter="(type, opts) => type === 'minute' ? opts.filter(o => +o.value % 15 === 0) : opts" />
      </van-picker-group>
    </van-popup>
    <van-popup v-model:show="showRank" round position="bottom">
      <van-picker title="段位要求" :columns="rankCols" @confirm="({ selectedValues }) => { form.levelLimit = selectedValues[0] || null; showRank = false }" @cancel="showRank = false" />
    </van-popup>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { showSuccessToast } from 'vant'
import { get, post } from '@/api/request'
import { RANKS } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const router = useRouter(), route = useRoute()
const form = reactive({ title: '', baseId: route.query.baseId ? Number(route.query.baseId) : 7, startTime: '', maxPlayers: 4, minPlayers: 4, duration: 3, matchScene: 2, feeSplitMode: 1, minRank: 0, maxRank: 0, autoCancelHours: 2, levelLimit: null, description: '', subscribe: 1 })
const bases = ref([]), showBase = ref(false), showTime = ref(false), showRank = ref(false), loading = ref(false)
const baseName = computed(() => bases.value.find(b => b.value === form.baseId)?.text || '')
const n = dayjs().add(2, 'hour')
const d = ref([n.format('YYYY'), n.format('MM'), n.format('DD')]), t = ref([n.format('HH'), '00'])
const minDate = new Date(), maxDate = dayjs().add(30, 'day').toDate()
const timeText = computed(() => (form.startTime ? dayjs(form.startTime).format('M月D日 HH:mm') : ''))
const rankCols = [{ text: '不限', value: 0 }, ...Object.entries(RANKS).map(([v, k]) => ({ text: k + '及以上', value: +v }))]
const onBase = ({ selectedValues }) => { form.baseId = selectedValues[0]; showBase.value = false }
const onTime = () => { form.startTime = `${d.value.join('-')} ${t.value.join(':')}:00`; showTime.value = false }
async function submit() {
  loading.value = true
  try {
    const r = await post('/app/match', form)
    showSuccessToast('发布成功')
    router.replace('/match/' + r.data.id)
  } finally { loading.value = false }
}
onMounted(async () => {
  const r = await get('/app/bases', { pageSize: 50 })
  bases.value = r.data.records.map(b => ({ text: b.name, value: b.id }))
})
</script>
<style scoped>
.presets { display: flex; gap: 8px; padding: 0 16px 12px; background: var(--van-cell-background); }
.preset { flex: 1; text-align: center; padding: 8px 0; border-radius: 10px; font-size: 13px; background: var(--van-gray-1, #f2f2f7); color: var(--van-text-color-2); }
.preset.on { background: var(--van-primary-color); color: #fff; font-weight: 600; }
</style>
