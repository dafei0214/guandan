<template>
  <div class="page no-tab">
    <NavBar title="俱乐部与门店">
      <template #right><span class="nav-act" @click="$router.push('/mine/org-apply')">申请入驻</span></template>
    </NavBar>
    <div class="filter-bar">
      <div class="segment" style="margin: 10px 16px 8px">
        <div :class="{ on: orgType === null }" @click="setType(null)">全部</div>
        <div :class="{ on: orgType === 1 }" @click="setType(1)">竞技俱乐部</div>
        <div :class="{ on: orgType === 2 }" @click="setType(2)">连锁门店</div>
      </div>
      <div class="cities">
        <span v-for="c in cities" :key="c" class="chip" :class="{ red: city === c }" @click="setCity(c)">{{ c || '全部城市' }}</span>
      </div>
    </div>
    <van-pull-refresh v-model="state.refreshing" @refresh="onRefresh">
      <van-list v-model:loading="state.loading" :finished="state.finished" finished-text="已加载全部认证组织" @load="onLoad">
        <div v-for="o in list" :key="o.id" class="card org-card" @click="$router.push('/org/' + o.id)">
          <img :src="o.cover || '/api/files/seed/base5.png'" class="o-cover" />
          <div class="o-body">
            <div class="o-top">
              <span class="chip" :class="o.orgType === 1 ? 'blue' : 'orange'">{{ o.orgType === 1 ? '竞技俱乐部' : '连锁门店' }}</span>
              <span class="chip green">官方认证</span>
              <span class="footnote ml">{{ o.city }}</span>
            </div>
            <div class="o-name ellipsis">{{ o.name }}</div>
            <div class="caption ellipsis">{{ o.intro || o.address }}</div>
            <div class="o-meta">
              <span><van-icon name="friends-o" /> {{ o.memberCount || 0 }} 位成员</span>
              <span><van-icon name="shop-o" /> {{ o.baseCount || 0 }} 家基地</span>
              <span class="go">进入主页 ›</span>
            </div>
          </div>
        </div>
        <van-empty v-if="state.finished && !list.length" description="暂无符合条件的俱乐部或门店" />
      </van-list>
    </van-pull-refresh>
  </div>
</template>
<script setup>
import { ref } from 'vue'
import { useList } from '@/utils/useList'
import NavBar from '@/components/NavBar.vue'

const orgType = ref(null)
const city = ref('')
const cities = ['', '南京', '苏州', '上海', '杭州', '合肥']
const { list, state, onLoad, onRefresh, reset } = useList('/app/v25/orgs', () => ({
  orgType: orgType.value ?? undefined,
  city: city.value || undefined
}), 10)

function setType(t) { orgType.value = t; reset() }
function setCity(c) { city.value = c; reset() }
</script>
<style scoped>
.nav-act { font-size: 14px; font-weight: 600; color: var(--ios-red); }
.cities { display: flex; gap: 8px; overflow-x: auto; padding: 2px 16px 12px; scrollbar-width: none; }
.cities::-webkit-scrollbar { display: none; }
.cities .chip { flex-shrink: 0; padding: 5px 12px; border-radius: 16px; }
.org-card { display: flex; gap: 12px; padding: 12px; }
.o-cover { width: 88px; height: 88px; border-radius: 12px; object-fit: cover; flex-shrink: 0; }
.o-body { flex: 1; min-width: 0; display: flex; flex-direction: column; justify-content: space-between; }
.o-top { display: flex; align-items: center; gap: 6px; }
.o-top .ml { margin-left: auto; }
.o-name { font-size: 17px; font-weight: 700; margin: 2px 0; }
.o-meta { display: flex; align-items: center; gap: 12px; font-size: 12px; color: var(--ios-text-2); margin-top: 6px; }
.o-meta .go { margin-left: auto; color: var(--ios-red); font-weight: 600; }
</style>
