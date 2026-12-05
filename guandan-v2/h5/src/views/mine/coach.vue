<template>
  <div class="page no-tab">
    <NavBar :title="me && !editing ? '陪打工作台' : '申请成为陪打师'" />
    <template v-if="loaded">
      <!-- 工作台 -->
      <template v-if="me && !editing">
        <div class="card card-pad stat">
          <img :src="me.avatar" class="av" />
          <div class="main">
            <div class="r1"><b class="ellipsis">{{ me.name }}</b><span class="chip" :class="SC[me.status][1]">{{ SC[me.status][0] }}</span></div>
            <div class="footnote">{{ me.level ? me.levelName + ' · ¥' + Number(me.priceHour) + '/小时' : '申请等级：' + (lvName(me.applyLevel) || '-') }}</div>
            <div v-if="me.level && me.applyLevel && me.applyLevel !== me.level" class="footnote" style="color:var(--ios-orange)">已申请调整为{{ lvName(me.applyLevel) }}，审核中</div>
            <div v-if="me.auditRemark && me.status !== 1" class="footnote">审核意见：{{ me.auditRemark }}</div>
          </div>
        </div>
        <van-cell-group inset>
          <van-cell v-if="me.status === 1 || me.status === 3" title="接单状态" :label="me.status === 1 ? '正在接单，牌友可以预约你' : '已暂停，牌友暂时无法预约'">
            <template #right-icon><van-switch :model-value="me.status === 1" size="22" @update:model-value="toggle" /></template>
          </van-cell>
          <van-cell title="评分 / 已完成" :value="`${Number(me.rating).toFixed(1)} 分 · ${me.orderCount} 单`" />
          <van-cell title="我的主页" is-link :to="'/coach/' + me.id" />
          <van-cell title="编辑资料 / 申请调级" is-link @click="startEdit" />
        </van-cell-group>
        <template v-if="me.level">
          <van-tabs v-model:active="tab" shrink color="var(--ios-red)" style="margin-top:12px" @change="reset">
            <van-tab v-for="t in TABS" :key="t[0]" :title="t[1]" :name="t[0]" />
          </van-tabs>
          <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="没有更多了" @load="onLoad">
            <div v-for="b in list" :key="b.id" class="card card-pad bk">
              <div class="r1"><b>{{ b.memberName }}</b><span class="chip" :class="ST[b.status][1]">{{ ST[b.status][0] }}</span></div>
              <div class="info">
                <div><van-icon name="clock-o" /> {{ fmt(b.bookDate, 'M月D日') }} {{ b.startTime }} 起 · {{ b.hours }} 小时</div>
                <div><van-icon name="location-o" /> {{ b.area }}{{ b.address ? ' · ' + b.address : '' }}</div>
                <div v-if="b.contactPhone && [1, 2].includes(b.status)"><van-icon name="phone-o" /> <a :href="'tel:' + b.contactPhone">{{ b.contactPhone }}</a></div>
                <div v-if="b.remark"><van-icon name="comment-o" /> {{ b.remark }}</div>
              </div>
              <div class="r3"><span class="footnote">实收 ¥{{ (Number(b.amount) - Number(b.commissionAmount || 0)).toFixed(2) }}（服务费 ¥{{ Number(b.commissionAmount || 0) }}）</span><b>¥{{ Number(b.amount) }}</b></div>
              <div v-if="b.rating" class="footnote">牌友评价：{{ '★'.repeat(b.rating) }} {{ b.review }}</div>
              <div v-if="b.cancelReason && [4, 5].includes(b.status)" class="footnote">{{ b.cancelReason }}</div>
              <div class="acts">
                <van-button v-if="b.status === 1" size="small" round plain @click="reject(b)">拒绝</van-button>
                <van-button v-if="b.status === 1" size="small" round type="primary" @click="act(b, 'confirm', '确认接受这笔预约？')">接受</van-button>
                <van-button v-if="b.status === 2 && started(b)" size="small" round type="primary" @click="act(b, 'finish', '陪打已结束，确认完成？')">完成</van-button>
              </div>
            </div>
            <van-empty v-if="state.finished && !list.length" image-size="60" description="暂无预约" />
          </van-list>
        </template>
      </template>

      <!-- 申请 / 编辑 -->
      <van-form v-else @submit="submit">
        <p v-if="!me" class="footnote" style="margin:12px 32px 0">提交资料后由平台审核并确定等级，按平台统一收费标准接单。手机号不会在主页展示。</p>
        <div class="section-title">基本资料</div>
        <van-cell-group inset>
          <van-field label="头像"><template #input><van-uploader v-model="avatar" :max-count="1" :after-read="upload" /></template></van-field>
          <van-field v-model="f.name" label="展示名" placeholder="牌友看到的名字" maxlength="30" :rules="[{ required: true, message: '请填写展示名' }]" />
          <van-field label="性别"><template #input><van-radio-group v-model="f.gender" direction="horizontal"><van-radio :name="1">男</van-radio><van-radio :name="2">女</van-radio></van-radio-group></template></van-field>
          <van-field v-model.number="f.playYears" type="digit" label="掼蛋年限" placeholder="年" />
          <van-field v-model="f.city" label="城市" placeholder="如 南京市" />
        </van-cell-group>
        <div class="section-title">申请等级</div>
        <div class="lvs">
          <div v-for="l in levels" :key="l.level" class="lv" :class="{ on: f.applyLevel === l.level }" @click="f.applyLevel = l.level">
            <b>{{ l.name }}</b><span>¥{{ Number(l.priceHour) }}/时</span><em>{{ l.requirement }}</em>
          </div>
        </div>
        <div class="section-title">可预约时间与区域</div>
        <van-cell-group inset>
          <van-field label="可约星期"><template #input>
            <van-checkbox-group v-model="weekdays" direction="horizontal" class="wkg"><van-checkbox v-for="n in 7" :key="n" :name="n" shape="square">{{ '一二三四五六日'[n - 1] }}</van-checkbox></van-checkbox-group>
          </template></van-field>
          <van-field v-model="f.timeStart" is-link readonly label="每日开始" @click="pickTime('timeStart')" />
          <van-field v-model="f.timeEnd" is-link readonly label="每日结束" @click="pickTime('timeEnd')" />
          <van-field v-model="f.areas" label="陪打区域" placeholder="多个用逗号分隔，如 新街口,鼓楼,线上复盘" :rules="[{ required: true, message: '请填写陪打区域' }]" />
        </van-cell-group>
        <div class="section-title">能力自评</div>
        <van-cell-group inset>
          <van-cell v-for="a in ABIL" :key="a[0]" :title="a[1]"><template #value><div class="sl"><van-slider v-model="f[a[0]]" :min="0" :max="100" active-color="var(--ios-red)" /><b>{{ f[a[0]] }}</b></div></template></van-cell>
          <van-field v-model="f.skills" label="擅长标签" placeholder="逗号分隔，如 记牌,复盘,新手教学" />
        </van-cell-group>
        <div class="section-title">展示内容</div>
        <van-cell-group inset>
          <van-field v-model="f.intro" type="textarea" rows="3" autosize label="个人简介" maxlength="500" show-word-limit />
          <van-field v-model="f.honors" type="textarea" rows="3" autosize label="战绩荣誉" placeholder="每行一条，如：2025 江苏公开赛 亚军" maxlength="1000" />
          <van-field v-model="f.talents" label="才艺" placeholder="如 古筝、相声、摄影" maxlength="300" />
          <van-field label="照片"><template #input><van-uploader v-model="photos" :max-count="9" multiple :after-read="upload" /></template></van-field>
        </van-cell-group>
        <div style="padding:16px;display:flex;gap:10px">
          <van-button v-if="me" round block plain @click="editing = false">取消</van-button>
          <van-button round block type="primary" native-type="submit" :loading="saving">{{ me ? '保存' : '提交申请' }}</van-button>
        </div>
      </van-form>
      <van-popup v-model:show="tp.show" round position="bottom">
        <van-time-picker v-model="tp.val" :filter="(t, o) => t === 'minute' ? o.filter(x => ['00', '30'].includes(x.value)) : o" title="选择时间" @confirm="confirmTime" @cancel="tp.show = false" />
      </van-popup>
    </template>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import service, { get, post, put } from '@/api/request'
import { useList } from '@/utils/useList'
import { fmt } from '@/utils'
import NavBar from '@/components/NavBar.vue'
const SC = { 0: ['待审核', 'orange'], 1: ['接单中', 'green'], 2: ['已驳回', 'red'], 3: ['暂停接单', 'gray'] }
const ST = { 0: ['待支付', 'orange'], 1: ['待确认', 'blue'], 2: ['已确认', 'green'], 3: ['已完成', 'gray'], 4: ['已取消', 'gray'], 5: ['已拒绝', 'red'] }
const TABS = [[1, '待确认'], [2, '已确认'], [3, '已完成'], ['all', '全部']]
const ABIL = [['abilitySkill', '牌技'], ['abilityCoop', '配合'], ['abilityTeach', '讲解'], ['abilityMind', '心态']]
const me = ref(null), levels = ref([]), loaded = ref(false), editing = ref(false), saving = ref(false), tab = ref(1)
const avatar = ref([]), photos = ref([]), weekdays = ref([1, 2, 3, 4, 5, 6, 7])
const f = reactive({ name: '', gender: 1, playYears: null, city: '', areas: '', applyLevel: 1, timeStart: '10:00', timeEnd: '22:00', skills: '', intro: '', honors: '', talents: '', abilitySkill: 80, abilityCoop: 80, abilityTeach: 80, abilityMind: 80 })
const tp = reactive({ show: false, key: '', val: ['10', '00'] })
const lvName = l => levels.value.find(x => x.level === l)?.name
const started = b => dayjs(b.bookDate + ' ' + b.startTime).isBefore(dayjs())
const { list, state, onLoad, reset } = useList('/app/coach/me/bookings', () => ({ status: tab.value === 'all' ? undefined : tab.value }), 20)
function pickTime(k) { tp.key = k; tp.val = f[k].split(':'); tp.show = true }
function confirmTime({ selectedValues }) { f[tp.key] = selectedValues.join(':'); tp.show = false }
async function upload(items) {
  for (const it of [].concat(items)) {
    it.status = 'uploading'; it.message = '上传中'
    try { const fd = new FormData(); fd.append('file', it.file); const r = await service.post('/common/upload', fd); it.url = r.data.url; it.status = 'done' } catch { it.status = 'failed'; it.message = '上传失败' }
  }
}
function startEdit() {
  const c = me.value
  Object.keys(f).forEach(k => { if (c[k] !== undefined && c[k] !== null) f[k] = c[k] })
  f.applyLevel = c.applyLevel || c.level || 1
  weekdays.value = (c.weekdays || '').split(',').filter(Boolean).map(Number)
  avatar.value = c.avatar ? [{ url: c.avatar }] : []
  photos.value = (c.photos || '').split(',').filter(Boolean).map(url => ({ url }))
  editing.value = true
}
async function submit() {
  if (!weekdays.value.length) return showToast('请选择可约星期')
  if (f.timeEnd <= f.timeStart) return showToast('结束时间需晚于开始时间')
  saving.value = true
  try {
    const body = { ...f, weekdays: [...weekdays.value].sort().join(','), avatar: avatar.value[0]?.url || null, photos: photos.value.map(p => p.url).filter(Boolean).join(',') || null }
    const r = await post('/app/coach/apply', body)
    showSuccessToast(r.msg); editing.value = false; await load()
  } finally { saving.value = false }
}
async function toggle(open) {
  const r = await put('/app/coach/me/open', { open }); showSuccessToast(r.msg); load()
}
async function act(b, a, msg) {
  await showConfirmDialog({ title: '提示', message: msg })
  const r = await post(`/app/coach/me/bookings/${b.id}/${a}`); showSuccessToast(r.msg); reset()
}
async function reject(b) {
  await showConfirmDialog({ title: '拒绝预约', message: `拒绝后 ¥${Number(b.amount)} 将全额退回给 ${b.memberName}，确定吗？` })
  const r = await post(`/app/coach/me/bookings/${b.id}/reject`, { reason: '时间冲突，无法接单' }); showSuccessToast(r.msg); reset()
}
async function load() { me.value = (await get('/app/coach/me')).data }
onMounted(async () => {
  levels.value = (await get('/app/coach/levels')).data || []
  await load(); loaded.value = true
})
</script>
<style scoped>
.stat { display: flex; gap: 12px; align-items: center; } .av { width: 60px; height: 60px; border-radius: 50%; object-fit: cover; background: var(--ios-fill); flex-shrink: 0; }
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; }
.r1 { display: flex; align-items: center; gap: 8px; } .r1 b { flex: 1; min-width: 0; font-size: 16px; } .r1 .chip { flex-shrink: 0; }
.bk { display: flex; flex-direction: column; gap: 8px; }
.info { font-size: 14px; display: flex; flex-direction: column; gap: 4px; color: var(--ios-text-2); } .info a { color: var(--ios-blue); }
.r3 { display: flex; justify-content: space-between; align-items: baseline; gap: 8px; } .r3 b { color: var(--ios-red); font-size: 18px; flex-shrink: 0; }
.acts { display: flex; justify-content: flex-end; gap: 8px; } .acts:empty { display: none; }
.lvs { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; padding: 0 16px; }
.lv { padding: 10px 12px; border-radius: 12px; background: var(--ios-card); display: flex; flex-direction: column; gap: 2px; border: 1.5px solid transparent; }
.lv b { font-size: 15px; } .lv span { color: var(--ios-red); font-size: 13px; font-weight: 600; } .lv em { font-style: normal; font-size: 11px; color: var(--ios-text-2); line-height: 1.4; }
.lv.on { border-color: var(--ios-red); background: rgba(255,59,48,.06); }
.wkg { flex-wrap: wrap; gap: 6px 0; }
.sl { display: flex; align-items: center; gap: 12px; width: 170px; } .sl .van-slider { flex: 1; } .sl b { width: 26px; text-align: right; color: var(--ios-text); }
</style>
