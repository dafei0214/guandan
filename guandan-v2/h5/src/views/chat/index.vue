<template>
  <div class="page no-tab chat-hub">
    <NavBar title="私信 · 好友 · 群组">
      <template #right>
        <van-icon name="add-o" size="21" color="#c81e1e" @click="createGrpShow = true" />
      </template>
    </NavBar>

    <van-tabs v-model:active="tab" sticky color="#c81e1e" title-active-color="#c81e1e">
      <!-- Tab 1: 会话（含陌生人私信折叠盒） -->
      <van-tab :title="totalUnread ? `会话(${totalUnread})` : '会话'" name="convs">
        <div v-if="strangers.length" class="card str-box" @click="strOpen = !strOpen">
          <div class="av-ic str"><van-icon name="envelop-o" size="20" /></div>
          <div class="cv-mid">
            <div class="cv-t"><b>陌生人私信</b><span class="footnote">{{ strangers.length }} 人打招呼</span></div>
            <div class="footnote ellipsis">{{ strangers[0]?.title }}：{{ strangers[0]?.lastMsgPreview }}</div>
          </div>
          <van-badge v-if="strangerUnread" :content="strangerUnread" />
          <van-icon :name="strOpen ? 'arrow-up' : 'arrow-down'" color="var(--ios-text-3)" />
        </div>
        <div v-if="strOpen && strangers.length" class="card sub-str">
          <div v-for="s in strangers" :key="s.id" class="cv-row" @click="$router.push('/chat/room/' + s.id)">
            <div class="av" :style="{ background: RANK_COLORS[s.rankLevel || 1] || '#64748b' }">{{ (s.title || '友').slice(0, 1) }}</div>
            <div class="cv-mid">
              <div class="cv-t"><b>{{ s.title }}</b><small>{{ friendlyTime(s.lastMsgTime) }}</small></div>
              <div class="footnote ellipsis">{{ s.lastMsgPreview || '发来一条私信' }}</div>
            </div>
            <van-badge v-if="s.unread" :content="s.unread" />
          </div>
        </div>

        <div class="card cv-list">
          <div v-for="c in convs" :key="c.id" class="cv-row" :class="{ pinned: c.isPinned === 1 }" @click="$router.push('/chat/room/' + c.id)">
            <div v-if="c.convType === 2" class="av-ic grp"><van-icon name="friends" size="21" /></div>
            <div v-else class="av" :style="{ background: RANK_COLORS[c.rankLevel || 1] || '#3b82f6' }">
              <img v-if="c.avatar" :src="c.avatar" alt="" /><template v-else>{{ (c.title || '友').slice(0, 1) }}</template>
            </div>
            <div class="cv-mid">
              <div class="cv-t">
                <b class="ellipsis"><em v-if="c.convType === 2" class="g-badge">群</em>{{ c.title }}</b>
                <small>{{ friendlyTime(c.lastMsgTime) }}</small>
              </div>
              <div class="footnote ellipsis">{{ c.lastMsgPreview || '开始聊天吧' }}</div>
            </div>
            <van-badge v-if="c.unread" :content="c.unread" max="99" />
          </div>
          <van-empty v-if="!convs.length && !strangers.length" description="暂无会话，去「好友」或「群组」发起聊天吧" />
        </div>
      </van-tab>

      <!-- Tab 2: 好友与申请 -->
      <van-tab :title="pendingCount ? `好友(${pendingCount})` : '好友'" name="friends">
        <div class="search-row">
          <van-search v-model="userKw" shape="round" placeholder="按昵称 / 手机号搜索添加牌友" @search="searchUsers" @clear="foundUsers = []" style="flex:1;padding:0;background:transparent" />
        </div>
        <div v-if="foundUsers.length" class="card">
          <div v-for="u in foundUsers" :key="u.id" class="cv-row">
            <div class="av" :style="{ background: RANK_COLORS[u.rankLevel || 1] || '#3b82f6' }">{{ (u.nickname || '牌').slice(0, 1) }}</div>
            <div class="cv-mid"><b>{{ u.nickname }}</b><div class="footnote">{{ u.city || '山城牌友' }}</div></div>
            <van-button v-if="u.isFriend" size="mini" round plain @click="openDm(u.id)">私聊</van-button>
            <template v-else>
              <van-button size="mini" round plain @click="openDm(u.id)">私信</van-button>
              <van-button size="mini" round type="primary" color="#c81e1e" @click="applyFriend(u)">+ 好友</van-button>
            </template>
          </div>
        </div>

        <template v-if="applies.length">
          <div class="section-title">好友申请 ({{ applies.length }})</div>
          <div class="card">
            <div v-for="a in applies" :key="a.id" class="cv-row">
              <div class="av" :style="{ background: RANK_COLORS[a.fromRank || 1] || '#f59e0b' }">{{ (a.fromName || '友').slice(0, 1) }}</div>
              <div class="cv-mid"><b>{{ a.fromName }}</b><div class="footnote ellipsis">{{ a.helloMsg }}</div></div>
              <template v-if="a.status === 0">
                <van-button size="mini" round plain @click="handleApply(a, false)">拒绝</van-button>
                <van-button size="mini" round type="success" @click="handleApply(a, true)">同意</van-button>
              </template>
              <span v-else class="footnote">{{ a.status === 1 ? '已同意' : '已拒绝' }}</span>
            </div>
          </div>
        </template>

        <div class="section-title">我的好友 ({{ friends.length }})</div>
        <div class="card">
          <div v-for="f in friends" :key="f.id" class="cv-row" @click="openDm(f.friendId)">
            <div class="av" :style="{ background: RANK_COLORS[f.rankLevel || 1] || '#3b82f6' }">
              <img v-if="f.avatar" :src="f.avatar" alt="" /><template v-else>{{ (f.alias || f.nickname || '友').slice(0, 1) }}</template>
            </div>
            <div class="cv-mid">
              <b>{{ f.alias || f.nickname }} <van-icon v-if="f.isStar" name="star" color="#f59e0b" size="13" /></b>
              <div class="footnote">{{ f.alias ? `昵称：${f.nickname}` : (f.city || '点击发起私聊') }}</div>
            </div>
            <van-icon name="ellipsis" color="var(--ios-text-3)" style="padding:6px" @click.stop="openFriendMenu(f)" />
          </div>
          <van-empty v-if="!friends.length" :image-size="64" description="暂无好友，可在上方搜索添加" />
        </div>
      </van-tab>

      <!-- Tab 3: 多人群组 -->
      <van-tab title="群组" name="groups">
        <div class="grp-ops">
          <van-button size="small" round type="primary" color="#c81e1e" icon="plus" style="flex:1" @click="createGrpShow = true">创建新群</van-button>
          <van-button size="small" round plain type="primary" style="flex:1" @click="joinCodeShow = true">邀请码入群</van-button>
        </div>
        <div class="section-title">我加入的群 ({{ myGroups.length }})</div>
        <div class="card">
          <div v-for="g in myGroups" :key="g.id" class="cv-row" @click="$router.push('/chat/room/' + g.convId)">
            <div class="av-ic grp"><van-icon name="friends" size="20" /></div>
            <div class="cv-mid">
              <b>{{ g.name }}</b>
              <div class="footnote">{{ GRP_TYPE[g.groupType] }} · {{ g.memberCount }}人 · 邀请码 {{ g.inviteCode }}</div>
            </div>
            <van-icon name="arrow" color="var(--ios-text-3)" />
          </div>
          <van-empty v-if="!myGroups.length" :image-size="56" description="暂未加入群组" />
        </div>

        <div class="section-title">公开群组广场</div>
        <div class="card">
          <div v-for="g in publicGroups" :key="g.id" class="cv-row">
            <div class="av-ic pub"><van-icon name="cluster-o" size="20" /></div>
            <div class="cv-mid">
              <b>{{ g.name }}</b>
              <div class="footnote ellipsis">{{ g.notice || `${GRP_TYPE[g.groupType]} · ${g.memberCount}人` }}</div>
            </div>
            <van-button size="mini" round :type="g.joined ? 'default' : 'primary'" :plain="g.joined" color="#c81e1e" @click="joinOrOpenGroup(g)">
              {{ g.joined ? '进入' : '加入' }}
            </van-button>
          </div>
        </div>
      </van-tab>
    </van-tabs>

    <!-- 创建群组弹窗 -->
    <van-dialog v-model:show="createGrpShow" title="创建牌友群组" show-cancel-button @confirm="doCreateGroup">
      <div style="padding:10px 14px">
        <van-field v-model="grpForm.name" label="群名称" placeholder="如：沙坪坝周末掼蛋群" maxlength="40" />
        <van-field v-model="grpForm.notice" type="textarea" rows="3" label="群公告" placeholder="选填，倡导文明竞技" maxlength="200" />
      </div>
    </van-dialog>

    <!-- 邀请码入群 -->
    <van-dialog v-model:show="joinCodeShow" title="通过邀请码入群" show-cancel-button @confirm="doJoinByCode">
      <div style="padding:12px 14px">
        <van-field v-model.trim="joinCode" placeholder="输入群邀请码（如 SCYG8888 / EV0005）" maxlength="16" />
      </div>
    </van-dialog>

    <!-- 好友操作菜单 -->
    <van-action-sheet v-model:show="fSheet.show" :title="fSheet.f?.alias || fSheet.f?.nickname" :actions="friendActions" cancel-text="取消" @select="onFriendAct" />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { del, get, post, put } from '@/api/request'
import { friendlyTime, RANK_COLORS } from '@/utils'
import { useUserStore } from '@/store/user'
import NavBar from '@/components/NavBar.vue'

const GRP_TYPE = { 1: '自建群', 2: '约局群', 3: '俱乐部群', 4: '赛事群' }
const router = useRouter(), user = useUserStore()
const tab = ref('convs'), strOpen = ref(false)
const convs = ref([]), strangers = ref([]), totalUnread = ref(0), strangerUnread = ref(0)
const friends = ref([]), applies = ref([]), userKw = ref(''), foundUsers = ref([])
const myGroups = ref([]), publicGroups = ref([])
const createGrpShow = ref(false), grpForm = reactive({ name: '', notice: '' })
const joinCodeShow = ref(false), joinCode = ref('')
const fSheet = reactive({ show: false, f: null })

const pendingCount = computed(() => applies.value.filter(a => a.status === 0).length)
const friendActions = computed(() => [
  { name: '发起私聊', act: 'dm' },
  { name: fSheet.f?.isStar ? '取消星标' : '⭐ 设为星标好友', act: 'star' },
  { name: '修改备注名', act: 'alias' },
  { name: '拉黑屏蔽', act: 'block', color: '#d97706' },
  { name: '删除好友', act: 'del', color: '#dc2626' }
])

async function loadAll() {
  const [rc, rf, ra, rmg, rpg] = await Promise.all([
    get('/app/im/convs'),
    get('/app/im/friends'),
    get('/app/im/friends/applies'),
    get('/app/im/groups', { onlyMine: true }),
    get('/app/im/groups', { onlyMine: false })
  ])
  convs.value = rc.data?.convs || []
  strangers.value = rc.data?.strangers || []
  totalUnread.value = Number(rc.data?.totalUnread || 0)
  strangerUnread.value = Number(rc.data?.strangerUnread || 0)
  friends.value = rf.data || []
  applies.value = ra.data || []
  myGroups.value = rmg.data || []
  publicGroups.value = rpg.data || []
  user.load()
}
async function searchUsers() {
  if (!userKw.value.trim()) { foundUsers.value = []; return }
  foundUsers.value = (await get('/app/im/users/search', { keyword: userKw.value.trim() })).data || []
  if (!foundUsers.value.length) showToast('未找到匹配的牌友')
}
async function applyFriend(u) {
  await post('/app/im/friends/apply', { toMemberId: u.id, helloMsg: '你好，在山城约掼想加你为牌友！', source: 'search' })
  showSuccessToast('好友申请已发送')
}
async function handleApply(a, accept) {
  await post(`/app/im/friends/applies/${a.id}/handle?accept=${accept}`)
  showSuccessToast(accept ? '已添加为好友' : '已拒绝'); loadAll()
}
async function openDm(targetId) {
  const r = await post(`/app/im/convs/direct/${targetId}`)
  router.push('/chat/room/' + r.data.id)
}
function openFriendMenu(f) { fSheet.f = f; fSheet.show = true }
async function onFriendAct(it) {
  const f = fSheet.f; fSheet.show = false
  if (it.act === 'dm') return openDm(f.friendId)
  if (it.act === 'star') {
    await put(`/app/im/friends/${f.friendId}`, { isStar: f.isStar ? 0 : 1 }); loadAll()
  } else if (it.act === 'alias') {
    const val = window.prompt('请输入好友备注名', f.alias || '')
    if (val !== null) { await put(`/app/im/friends/${f.friendId}`, { alias: val }); showSuccessToast('已更新备注'); loadAll() }
  } else if (it.act === 'block') {
    await showConfirmDialog({ title: '拉黑屏蔽', message: `拉黑「${f.nickname}」后双方将无法收发私信？` })
    await post(`/app/im/friends/${f.friendId}/block?block=true`); showSuccessToast('已拉黑'); loadAll()
  } else if (it.act === 'del') {
    await showConfirmDialog({ title: '删除好友', message: `确定解除与「${f.nickname}」的好友关系？` })
    await del(`/app/im/friends/${f.friendId}`); showSuccessToast('已删除'); loadAll()
  }
}
async function doCreateGroup() {
  if (grpForm.name.trim().length < 2) return showToast('群名称至少 2 个字')
  const r = await post('/app/im/groups', { name: grpForm.name.trim(), notice: grpForm.notice.trim(), groupType: 1 })
  grpForm.name = ''; grpForm.notice = ''; showSuccessToast('建群成功')
  router.push('/chat/room/' + r.data.convId)
}
async function doJoinByCode() {
  if (!joinCode.value) return showToast('请输入邀请码')
  const r = await post('/app/im/groups/join', { inviteCode: joinCode.value })
  joinCode.value = ''; showSuccessToast('已加入群聊')
  router.push('/chat/room/' + r.data.convId)
}
async function joinOrOpenGroup(g) {
  if (g.joined) return router.push('/chat/room/' + g.convId)
  const r = await post('/app/im/groups/join', { groupId: g.id })
  showSuccessToast('已加入群聊'); router.push('/chat/room/' + r.data.convId)
}
onMounted(loadAll)
</script>

<style scoped>
.str-box { display: flex; align-items: center; gap: 11px; padding: 12px 14px; margin-top: 10px; border-left: 3px solid #f59e0b; cursor: pointer; }
.sub-str { background: rgba(245,158,11,.05); }
.cv-list { margin-top: 10px; }
.cv-row { display: flex; align-items: center; gap: 11px; padding: 12px 14px; border-bottom: .5px solid var(--ios-sep); cursor: pointer; }
.cv-row:last-child { border-bottom: none; }
.cv-row.pinned { background: rgba(200,30,30,.04); }
.av, .av-ic { width: 42px; height: 42px; border-radius: 50%; color: #fff; font-weight: 700; font-size: 16px; display: flex; align-items: center; justify-content: center; overflow: hidden; flex-shrink: 0; }
.av img { width: 100%; height: 100%; object-fit: cover; }
.av-ic.grp { border-radius: 12px; background: linear-gradient(135deg, #c81e1e, #991b1b); }
.av-ic.pub { border-radius: 12px; background: linear-gradient(135deg, #2563eb, #1d4ed8); }
.av-ic.str { border-radius: 12px; background: linear-gradient(135deg, #f59e0b, #d97706); }
.cv-mid { flex: 1; min-width: 0; }
.cv-t { display: flex; justify-content: space-between; align-items: center; gap: 6px; margin-bottom: 2px; font-size: 14.5px; }
.cv-t small { font-size: 11px; color: var(--ios-text-3); flex-shrink: 0; }
.g-badge { font-style: normal; font-size: 10px; background: #fee2e2; color: #b91c1c; padding: 0 5px; border-radius: 4px; margin-right: 4px; }
.search-row { padding: 10px 14px 4px; }
.grp-ops { display: flex; gap: 10px; padding: 12px 14px 2px; }
</style>
