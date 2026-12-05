<template>
  <div class="page no-tab" style="padding-bottom:84px">
    <NavBar :title="pickMode ? '选择收货地址' : '收货地址'" />
    <div style="height:10px" />

    <div v-for="a in list" :key="a.id" class="card card-pad acard" @click="onTap(a)">
      <div class="atop">
        <b>{{ a.receiver }}</b>
        <span class="caption">{{ a.phone }}</span>
        <span v-if="a.isDefault === 1" class="chip red">默认</span>
      </div>
      <div class="caption addr-txt">{{ [a.province, a.city, a.district].filter(Boolean).join('') }} {{ a.detail }}</div>
      <div class="afoot" @click.stop>
        <van-button v-if="a.isDefault !== 1" size="mini" round plain @click="setDefault(a)">设为默认</van-button>
        <span v-else class="footnote" style="color:var(--ios-red)">当前默认地址</span>
        <div class="ml">
          <van-button size="mini" round plain icon="edit" @click="openForm(a)">编辑</van-button>
          <van-button size="mini" round plain type="danger" icon="delete-o" @click="remove(a)">删除</van-button>
        </div>
      </div>
    </div>

    <van-empty v-if="loaded && !list.length" description="还没有收货地址" />

    <div class="bar">
      <van-button round block type="primary" icon="plus" @click="openForm()">新增收货地址</van-button>
    </div>

    <van-popup v-model:show="pop" position="bottom" round closeable :close-on-click-overlay="false">
      <div class="form-box">
        <div class="ftitle">{{ form.id ? '编辑收货地址' : '新增收货地址' }}</div>
        <van-cell-group inset>
          <van-field v-model="form.receiver" label="收货人" placeholder="请输入收货人姓名" maxlength="20" />
          <van-field v-model="form.phone" label="手机号" type="tel" placeholder="11位手机号" maxlength="11" />
          <van-field v-model="form.province" label="省份" placeholder="如：江苏省 / 重庆市" maxlength="20" />
          <van-field v-model="form.city" label="城市" placeholder="如：南京市（必填）" maxlength="20" />
          <van-field v-model="form.district" label="区/县" placeholder="如：秦淮区" maxlength="20" />
          <van-field v-model="form.detail" label="详细地址" type="textarea" rows="2" placeholder="街道、门牌号、小区楼栋" maxlength="120" />
          <van-cell title="设为默认地址">
            <template #right-icon><van-switch v-model="isDef" size="22" active-color="var(--ios-red)" /></template>
          </van-cell>
        </van-cell-group>
        <div style="padding:16px 16px 0">
          <van-button round block type="primary" :loading="saving" @click="save">保存地址</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { del, get, post } from '@/api/request'
import NavBar from '@/components/NavBar.vue'

const route = useRoute(), router = useRouter()
const pickMode = computed(() => route.query.pick === '1')
const list = ref([]), loaded = ref(false), pop = ref(false), saving = ref(false), isDef = ref(false)
const form = reactive({ id: null, receiver: '', phone: '', province: '', city: '', district: '', detail: '' })

async function load() {
  try { list.value = (await get('/app/shop/addresses')).data || [] } finally { loaded.value = true }
}

function onTap(a) {
  if (!pickMode.value) return
  sessionStorage.setItem('shop_pick_addr', String(a.id))
  router.back()
}

function openForm(a) {
  Object.assign(form, a ? { id: a.id, receiver: a.receiver, phone: a.phone, province: a.province || '', city: a.city || '', district: a.district || '', detail: a.detail } : { id: null, receiver: '', phone: '', province: '', city: '', district: '', detail: '' })
  isDef.value = a ? a.isDefault === 1 : list.value.length === 0
  pop.value = true
}

async function save() {
  if (!form.receiver.trim() || !form.phone.trim() || !form.city.trim() || !form.detail.trim()) return showToast('请完整填写收货人、手机号、城市和详细地址')
  saving.value = true
  try {
    const r = await post('/app/shop/addresses', { ...form, isDefault: isDef.value ? 1 : 0 })
    showSuccessToast('已保存')
    pop.value = false
    if (pickMode.value && r.data?.id) {
      sessionStorage.setItem('shop_pick_addr', String(r.data.id))
      return router.back()
    }
    load()
  } finally { saving.value = false }
}

async function setDefault(a) {
  await post('/app/shop/addresses', { ...a, isDefault: 1 })
  showSuccessToast('已设为默认')
  load()
}

async function remove(a) {
  await showConfirmDialog({ title: '删除地址', message: `确定删除「${a.receiver}」的收货地址吗？` })
  await del('/app/shop/addresses/' + a.id)
  showSuccessToast('已删除')
  load()
}

onMounted(load)
</script>
<style scoped>
.acard { display: flex; flex-direction: column; gap: 6px; }
.atop { display: flex; align-items: center; gap: 8px; font-size: 16px; }
.addr-txt { line-height: 1.5; }
.afoot { display: flex; align-items: center; padding-top: 8px; border-top: .5px solid var(--ios-sep); margin-top: 2px; }
.ml { margin-left: auto; display: flex; gap: 8px; }
.bar { position: fixed; left: 0; right: 0; bottom: 0; z-index: 20; background: var(--ios-card); border-top: .5px solid var(--ios-sep); padding: 10px 16px calc(10px + env(safe-area-inset-bottom)); }
.form-box { padding: 18px 0 calc(18px + env(safe-area-inset-bottom)); background: var(--ios-bg); }
.ftitle { text-align: center; font-size: 16px; font-weight: 700; margin-bottom: 14px; }
</style>
