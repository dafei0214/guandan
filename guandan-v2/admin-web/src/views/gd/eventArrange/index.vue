<template>
  <div class="arr">
    <div class="gd-card bar">
      <el-select v-model="eventId" filterable placeholder="选择赛事" style="width:280px" @change="onEvent">
        <el-option v-for="e in events" :key="e.id" :value="e.id" :label="e.name">
          <span>{{ e.name }}</span><span class="opt-st"><DictTag type="gd_event_status" :value="e.status" /></span>
        </el-option>
      </el-select>
      <template v-if="ev">
        <div class="chips">
          <span class="chip">{{ board.individual ? '个人赛' : '队伍赛' }}</span>
          <span class="chip">{{ FMT_MAP[ev.format] || '积分编排赛' }}</span>
          <span class="chip">第 {{ ev.currentRound || 0 }}/{{ ev.totalRounds || '-' }} 轮</span>
          <span class="chip">{{ ev.dealsPerRound || 9 }}副 · {{ ev.roundMinutes || 50 }}分</span>
          <span class="chip">签到 {{ board.checkin?.checkedIn || 0 }}/{{ board.entryCount || 0 }}</span>
          <el-tag v-if="ev.roundLocked === 1" size="small" type="danger" effect="plain">桌次已锁</el-tag>
          <DictTag type="gd_event_status" :value="ev.status" />
        </div>
        <div class="spacer" />
        <HelpTip :width="400" content="v2.9 专业办赛引擎：支持 6 因子破同分（场分/级差分/升级数/对手分/累计分/胜轮次）、团体前 N 对成绩、2~A+ 级数快选、8 种判罚状态（弃权/判负/取消资格自动记 6:2）、奖惩微调、单桌/轮次锁、检录排重、工作人员分桌、A4 双签字纸质记录表、双二维码、现场抽奖与四模式大屏。" />
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" size="small" icon="Setting" :disabled="ev.status >= 2" @click="openSetting">比赛规则</el-button>
        <el-button size="small" icon="Checked" @click="openCheckin">检录排重</el-button>
        <el-button size="small" icon="User" @click="openWorkers">工作人员</el-button>
        <el-button size="small" icon="Present" @click="openLottery">现场抽奖</el-button>
        <el-dropdown trigger="click" @command="onMore">
          <el-button size="small" icon="MoreFilled">更多编排</el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-if="hasPerm('gd:eventArrange:arrange')" command="swap" :disabled="(board.tables?.length || 0) < 2 || ev.status >= 2">手动调桌</el-dropdown-item>
              <el-dropdown-item v-if="hasPerm('gd:eventArrange:arrange')" command="lock" :disabled="!ev.currentRound || ev.status >= 2">{{ ev.roundLocked === 1 ? '解除桌次锁定' : '锁定当前轮桌次' }}</el-dropdown-item>
              <el-dropdown-item v-if="hasPerm('gd:eventArrange:arrange')" command="addTable" :disabled="ev.status >= 2">临时加 1 桌</el-dropdown-item>
              <el-dropdown-item v-if="hasPerm('gd:eventArrange:arrange') && !board.individual" command="pairRandom" :disabled="!!ev.currentRound || ev.status >= 2" divided>单人随机配对组队</el-dropdown-item>
              <el-dropdown-item v-if="hasPerm('gd:eventArrange:arrange') && !board.individual" command="pairOrder" :disabled="!!ev.currentRound || ev.status >= 2">单人顺序配对组队</el-dropdown-item>
              <el-dropdown-item command="conflicts" :disabled="!round" divided>查同单位对战</el-dropdown-item>
              <el-dropdown-item command="paper" :disabled="!board.tables?.length">打印纸质记录表 (A4)</el-dropdown-item>
              <el-dropdown-item command="qr" :disabled="!board.tables?.length">桌牌二维码 (A4)</el-dropdown-item>
              <el-dropdown-item command="dualQr">双二维码（选手+裁判）</el-dropdown-item>
              <el-dropdown-item command="exportInd" :disabled="!board.standings?.length" divided>导出 6 因子总榜 (CSV)</el-dropdown-item>
              <el-dropdown-item command="exportTeam" :disabled="!board.teamStandings?.length">导出团体榜 (CSV)</el-dropdown-item>
              <el-dropdown-item command="live" divided>打开 H5 实时榜</el-dropdown-item>
              <el-dropdown-item v-if="hasPerm('gd:award:add') && ev.status === 2" command="award">一键颁奖发证</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button size="small" icon="Monitor" @click="openScreen('board')">投屏大屏</el-button>
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" size="small" plain type="warning" icon="RefreshLeft" :disabled="!ev.currentRound || ev.status >= 2" @click="undo">撤销本轮</el-button>
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" size="small" type="primary" icon="Operation" :disabled="ev.status >= 2" @click="next">编排第 {{ (ev.currentRound || 0) + 1 }} 轮</el-button>
        <el-button v-if="hasPerm('gd:eventArrange:finish')" size="small" type="success" icon="Trophy" :disabled="!ev.currentRound || ev.status >= 2" @click="finish">结束发分</el-button>
      </template>
    </div>

    <div v-if="ev" class="main">
      <div class="gd-card panel grow2">
        <div class="ph">
          <span>对阵与成绩
            <el-radio-group v-if="ev.currentRound" v-model="round" size="small" style="margin-left:10px" @change="load">
              <el-radio-button v-for="r in ev.currentRound" :key="r" :value="r">第 {{ r }} 轮</el-radio-button>
            </el-radio-group>
          </span>
          <span class="sub">待确认 {{ board.pending || 0 }} 桌 · <el-switch v-model="auto" size="small" /> 自动刷新</span>
        </div>
        <div v-if="board.tables?.length" class="tables">
          <div v-for="t in board.tables" :key="t.id" class="tb" :class="['s' + t.status, { locked: t.locked === 1 }]">
            <div class="tb-h">
              <span class="tb-title">
                <b>{{ t.tableNo }} 号桌</b>
                <el-tag v-if="t.locked === 1" size="small" type="info" effect="plain">已锁</el-tag>
              </span>
              <span class="tb-tags">
                <el-tag v-if="t.penaltyA > 0" size="small" type="danger">A:{{ PEN_MAP[t.penaltyA] }}</el-tag>
                <el-tag v-if="t.penaltyB > 0" size="small" type="danger">B:{{ PEN_MAP[t.penaltyB] }}</el-tag>
                <DictTag type="gd_table_status" :value="t.status" />
              </span>
            </div>
            <div class="vs">
              <div class="side" :class="{ win: t.status === 2 && t.scoreA > t.scoreB }">
                <span class="nm" :title="t.namesA">{{ t.namesA || '待补位' }}</span>
                <span class="sc-box">
                  <em v-if="t.levelA" class="lv">{{ t.levelA }}级</em>
                  <span class="sc">{{ t.scoreA ?? '-' }}</span>
                </span>
              </div>
              <div class="side" :class="{ win: t.status === 2 && t.scoreB > t.scoreA }">
                <span class="nm" :title="t.namesB">{{ t.status === 4 ? '轮空' : (t.namesB || '待补位') }}</span>
                <span class="sc-box">
                  <em v-if="t.levelB && t.status !== 4" class="lv">{{ t.levelB }}级</em>
                  <span class="sc">{{ t.status === 4 ? '' : (t.scoreB ?? '-') }}</span>
                </span>
              </div>
            </div>
            <div class="tb-f">
              <span class="meta" :title="t.remark">{{ meta(t) }}</span>
              <span class="tb-ops">
                <el-button v-if="t.locked === 1 && hasPerm('gd:eventArrange:score') && ev.status < 2" link type="warning" @click="unlockOne(t)">解锁</el-button>
                <el-button v-if="t.status !== 4 && hasPerm('gd:eventArrange:score') && ev.status < 2" link type="primary" @click="openJudge(t)">{{ t.status === 2 ? '改判' : '录分' }}</el-button>
                <el-button v-if="t.locked !== 1 && ev.roundLocked !== 1 && hasPerm('gd:eventArrange:arrange') && ev.status < 2" link type="danger" icon="Delete" title="删除桌次" @click="removeTable(t)" />
              </span>
            </div>
          </div>
        </div>
        <el-empty v-else :image-size="80" :description="ev.currentRound ? '本轮无对阵' : '尚未编排，点击右上角“编排第 1 轮”开始比赛'" />
      </div>

      <div class="gd-card panel grow1">
        <div class="ph">
          <el-radio-group v-model="rankTab" size="small">
            <el-radio-button value="ind">总榜 (6因子)</el-radio-button>
            <el-radio-button value="team">团体榜 (前{{ ev.teamTopN || 2 }}对)</el-radio-button>
          </el-radio-group>
          <span class="sub">{{ rankTab === 'ind' ? '分·差·升·对·累·胜' : (board.teamStandings?.length || 0) + ' 个单位' }}</span>
        </div>
        <el-table v-if="rankTab === 'ind'" :data="board.standings" size="small" height="100%">
          <el-table-column label="#" width="44" align="center"><template #default="{ row }"><span class="no" :class="'n' + row.rank">{{ row.rank }}</span></template></el-table-column>
          <el-table-column prop="name" :label="board.individual ? '选手' : '队伍'" min-width="96" show-overflow-tooltip>
            <template #default="{ row }">
              <div>{{ row.name }}</div>
              <div v-if="row.unitName && row.unitName !== '个人'" class="u-sub">{{ row.unitName }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="point" label="场分" width="50" align="center" />
          <el-table-column prop="net" label="级差" width="48" align="center" />
          <el-table-column prop="score" label="升级" width="48" align="center" />
          <el-table-column prop="opponent" label="对手" width="50" align="center" />
          <el-table-column prop="cumul" label="累计" width="50" align="center" />
          <el-table-column label="胜/轮" width="52" align="center"><template #default="{ row }">{{ row.wins }}/{{ row.played }}</template></el-table-column>
        </el-table>
        <el-table v-else :data="board.teamStandings" size="small" height="100%" empty-text="报名表中填写“所属单位”后自动生成团体榜">
          <el-table-column label="#" width="44" align="center"><template #default="{ row }"><span class="no" :class="'n' + row.rank">{{ row.rank }}</span></template></el-table-column>
          <el-table-column prop="unitName" label="单位/俱乐部" min-width="110" show-overflow-tooltip>
            <template #default="{ row }">
              <div><b>{{ row.unitName }}</b> <span class="u-sub">({{ row.counted }}/{{ row.pairCount }}对)</span></div>
              <div class="u-sub" :title="row.detail">{{ row.detail }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="point" label="总分" width="54" align="center" />
          <el-table-column prop="net" label="级差" width="52" align="center" />
          <el-table-column prop="score" label="升级" width="52" align="center" />
          <el-table-column prop="opponent" label="对手" width="54" align="center" />
        </el-table>
      </div>
    </div>
    <div v-else class="gd-card empty"><el-empty description="请选择要编排的赛事" /></div>

    <!-- 专业裁判录分（逐副 / 2~A+ 级数快选 / 直接小分 + 8种判罚 + 微调 + 锁定） -->
    <el-dialog v-model="judge.visible" :title="`裁判录分 · 第 ${round} 轮 ${judge.t?.tableNo} 号桌`" width="740px" :close-on-click-modal="false" draggable>
      <el-alert v-if="judge.t?.locked === 1" type="warning" :closable="false" style="margin-bottom:10px">
        <template #title>
          该桌成绩已锁定，修改前请先
          <el-button link type="danger" @click="unlockInsideJudge">点击解锁成绩</el-button>
        </template>
      </el-alert>
      <div class="jvs">
        <span>A（东西）：{{ judge.t?.namesA || '待补位' }}</span>
        <b>{{ calc[0] }} : {{ calc[1] }}</b>
        <span>B（南北）：{{ judge.t?.namesB || '待补位' }}</span>
      </div>
      <div class="jbar">
        <el-radio-group v-model="judge.mode" size="small">
          <el-radio-button value="level">级数快选 (2~A+)</el-radio-button>
          <el-radio-button value="deals">逐副录入 (6分制)</el-radio-button>
          <el-radio-button value="total">直接录入小分</el-radio-button>
        </el-radio-group>
        <el-checkbox v-model="judge.lock">确认后锁定本桌成绩</el-checkbox>
      </div>

      <template v-if="judge.mode === 'level'">
        <div class="lv-row">
          <span class="lv-lbl">A 方级数（打过A选A+）：</span>
          <div class="lv-grid">
            <button v-for="lv in LEVELS" :key="'a' + lv" type="button" class="lv-btn" :class="{ on: judge.levelA === lv }" @click="judge.levelA = lv">{{ lv }}</button>
          </div>
        </div>
        <div class="lv-row">
          <span class="lv-lbl">B 方级数（打过A选A+）：</span>
          <div class="lv-grid">
            <button v-for="lv in LEVELS" :key="'b' + lv" type="button" class="lv-btn" :class="{ on: judge.levelB === lv }" @click="judge.levelB = lv">{{ lv }}</button>
          </div>
        </div>
      </template>

      <template v-else-if="judge.mode === 'deals'">
        <div v-for="(d, i) in judge.deals" :key="i" class="deal">
          <span class="di">第 {{ i + 1 }} 副</span>
          <el-radio-group v-model="d.w" size="small"><el-radio-button value="A">A 方胜</el-radio-button><el-radio-button value="B">B 方胜</el-radio-button></el-radio-group>
          <el-select v-model="d.t" size="small" style="width:170px"><el-option v-for="o in TYPES" :key="o.v" :value="o.v" :label="o.l" /></el-select>
          <el-button link type="danger" icon="Delete" @click="judge.deals.splice(i, 1)" />
        </div>
        <el-button size="small" icon="Plus" @click="judge.deals.push({ w: 'A', t: 1 })">添加一副</el-button>
      </template>

      <el-form v-else inline>
        <el-form-item label="A 方小分"><el-input-number v-model="judge.scoreA" :min="0" :max="999" /></el-form-item>
        <el-form-item label="B 方小分"><el-input-number v-model="judge.scoreB" :min="0" :max="999" /></el-form-item>
      </el-form>

      <el-divider content-position="left">判罚状态与奖惩微调（弃权/判负/取消资格自动按 6:2 计对手胜）</el-divider>
      <div class="pen-box">
        <div class="pen-row">
          <span class="lv-lbl">A 方判罚：</span>
          <el-radio-group v-model="judge.penaltyA" size="small">
            <el-radio-button v-for="(lbl, k) in PEN_MAP" :key="'pa' + k" :value="Number(k)">{{ lbl }}</el-radio-button>
          </el-radio-group>
        </div>
        <div class="pen-row">
          <span class="lv-lbl">B 方判罚：</span>
          <el-radio-group v-model="judge.penaltyB" size="small">
            <el-radio-button v-for="(lbl, k) in PEN_MAP" :key="'pb' + k" :value="Number(k)">{{ lbl }}</el-radio-button>
          </el-radio-group>
        </div>
        <div class="adj-grid">
          <label>A 场分微调 <el-input-number v-model="judge.adjPointA" :step="0.5" :precision="1" size="small" style="width:105px" /></label>
          <label>B 场分微调 <el-input-number v-model="judge.adjPointB" :step="0.5" :precision="1" size="small" style="width:105px" /></label>
          <label>A 级差微调 <el-input-number v-model="judge.adjNetA" :step="1" size="small" style="width:100px" /></label>
          <label>B 级差微调 <el-input-number v-model="judge.adjNetB" :step="1" size="small" style="width:100px" /></label>
        </div>
      </div>

      <el-input v-model="judge.remark" placeholder="裁判改判/判罚说明（选填）" maxlength="160" style="margin-top:10px" />
      <template #footer>
        <el-button @click="judge.visible = false">取消</el-button>
        <el-button type="primary" :loading="judge.saving" :disabled="judge.t?.locked === 1 && judge.lock" @click="saveJudge">确认成绩</el-button>
      </template>
    </el-dialog>

    <!-- 比赛规则与高级参数 -->
    <el-dialog v-model="setting.visible" title="比赛规则与高级参数" width="760px" :close-on-click-modal="false" draggable>
      <el-form label-width="112px">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="参赛形式">
              <el-radio-group v-model="setting.playMode" :disabled="!!ev?.currentRound">
                <el-radio :value="1">个人赛</el-radio><el-radio :value="2">队伍赛</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分级标签">
              <el-select v-model="setting.eventTag" style="width:100%">
                <el-option v-for="o in TAG_OPTS" :key="o.v" :value="o.v" :label="o.l" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="赛制">
              <el-select v-model="setting.format" style="width:100%">
                <el-option :value="1" label="积分编排赛（瑞士制）" />
                <el-option :value="2" label="随机团团转" />
                <el-option :value="3" label="单循环（贝格尔表）" />
                <el-option :value="4" label="双循环（贝格尔表）" />
                <el-option :value="5" label="单败淘汰赛" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="总轮数"><el-input-number v-model="setting.totalRounds" :min="1" :max="20" style="width:100%" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="每轮副数"><el-input-number v-model="setting.dealsPerRound" :min="1" :max="30" style="width:100%" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="每轮限时(分)"><el-input-number v-model="setting.roundMinutes" :min="5" :max="180" style="width:100%" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="轮空积分">
              <el-radio-group v-model="setting.byePoints">
                <el-radio :value="2">2 分</el-radio><el-radio :value="1.5">1.5 分</el-radio><el-radio :value="1">1 分</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="轮空计胜轮">
              <el-switch v-model="setting.byeCountWin" :active-value="1" :inactive-value="0" active-text="计胜" inactive-text="不计" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="同单位回避">
              <el-select v-model="setting.avoidSameUnit" style="width:100%">
                <el-option :value="0" label="不回避" /><el-option :value="1" label="首轮回避" /><el-option :value="2" label="全程回避" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="允许重复相遇">
              <el-switch v-model="setting.allowRematch" :active-value="1" :inactive-value="0" active-text="允许" inactive-text="避免" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="团体取前N对"><el-input-number v-model="setting.teamTopN" :min="1" :max="10" style="width:100%" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="破同分优先级">
              <el-input v-model="setting.rankFactors" placeholder="point,net,score,opponent,cumul,wins" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="赛事联系人"><el-input v-model="setting.contactName" maxlength="40" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系电话"><el-input v-model="setting.contactPhone" maxlength="20" /></el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="安全告知书"><el-input v-model="setting.safetyNotice" type="textarea" :rows="3" /></el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="setting.visible = false">取消</el-button>
        <el-button type="primary" @click="saveSetting">保存规则</el-button>
      </template>
    </el-dialog>

    <!-- 检录签到与排重 -->
    <el-dialog v-model="ck.visible" title="现场检录签到与重名排重" width="900px" :close-on-click-modal="false" draggable>
      <div class="kpi-row">
        <div class="kpi"><b>{{ ck.data.total || 0 }}</b><span>总报名</span></div>
        <div class="kpi ok"><b>{{ ck.data.checkedIn || 0 }}</b><span>已签到</span></div>
        <div class="kpi warn"><b>{{ ck.data.unchecked || 0 }}</b><span>未签到</span></div>
        <div class="kpi"><b>{{ ck.data.rate || 0 }}%</b><span>签到率</span></div>
        <div class="spacer" />
        <el-button size="small" @click="checkDuplicates">查重名/段位ID重复</el-button>
        <el-button size="small" icon="Monitor" @click="openScreen('checkin')">打开签到墙大屏</el-button>
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" size="small" type="success" @click="doAllCheckin(true)">全员签到</el-button>
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" size="small" plain type="warning" @click="doAllCheckin(false)">全部取消</el-button>
      </div>
      <div v-if="ck.dup" class="dup-box">
        <el-tag :type="ck.dup.dupNames?.length ? 'danger' : 'success'">重名组：{{ ck.dup.dupNames?.length || 0 }}</el-tag>
        <el-tag :type="ck.dup.dupCerts?.length ? 'danger' : 'success'" style="margin-left:8px">段位ID重复组：{{ ck.dup.dupCerts?.length || 0 }}</el-tag>
        <div v-for="g in ck.dup.dupNames || []" :key="'dn' + g.key" class="dup-line">重名「{{ g.key }}」（{{ g.count }}条）：{{ g.rows.map(x => x.fixedNo || ('#' + x.signupId)).join('、') }}</div>
        <div v-for="g in ck.dup.dupCerts || []" :key="'dc' + g.key" class="dup-line">重复段位号「{{ g.key }}」（{{ g.count }}条）：{{ g.rows.map(x => x.name).join('、') }}</div>
      </div>
      <div class="tool-inline">
        <el-input v-model="ck.kw" placeholder="搜索编号/姓名/单位" clearable size="small" style="width:240px" />
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" size="small" type="primary" :disabled="!ck.sel.length" @click="doBatchCheckin(true)">选中签到 ({{ ck.sel.length }})</el-button>
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" size="small" :disabled="!ck.sel.length" @click="doBatchCheckin(false)">选中取消</el-button>
      </div>
      <el-table :data="filteredTiles" size="small" max-height="380" @selection-change="v => ck.sel = v.map(x => x.id)">
        <el-table-column type="selection" width="44" />
        <el-table-column prop="fixedNo" label="编号" width="90" />
        <el-table-column prop="name" label="选手/搭档" min-width="160" />
        <el-table-column prop="unitName" label="单位/俱乐部" min-width="140" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" width="118" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }"><el-tag :type="row.checkedIn ? 'success' : 'info'" size="small">{{ row.checkedIn ? '已签到' : '未签到' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="90" align="center">
          <template #default="{ row }">
            <el-button v-if="hasPerm('gd:eventArrange:arrange')" link :type="row.checkedIn ? 'warning' : 'success'" @click="toggleSingleCheckin(row)">{{ row.checkedIn ? '取消' : '签到' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 工作人员分桌指派 -->
    <el-dialog v-model="wk.visible" title="赛事工作人员与裁判分桌" width="880px" :close-on-click-modal="false" draggable>
      <div class="tool-inline" style="margin-bottom:10px">
        <el-select v-model="wk.fromEventId" placeholder="选择历史赛事一键拉取工作人员" clearable size="small" style="width:290px">
          <el-option v-for="e in events.filter(x => x.id !== eventId)" :key="e.id" :value="e.id" :label="e.name" />
        </el-select>
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" size="small" :disabled="!wk.fromEventId" @click="pullHistoryWorkers">从历史赛事拉取</el-button>
        <div class="spacer" />
        <span class="sub">绑定「会员ID」后，该会员可在 H5「我的 → 裁判」中管理对应桌号范围</span>
      </div>
      <el-form v-if="hasPerm('gd:eventArrange:arrange')" inline size="small" class="wk-form">
        <el-form-item label="会员ID"><el-input-number v-model="wk.form.memberId" :min="1" :controls="false" placeholder="选填" style="width:82px" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="wk.form.name" style="width:100px" /></el-form-item>
        <el-form-item label="手机"><el-input v-model="wk.form.phone" style="width:120px" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="wk.form.workType" style="width:102px">
            <el-option :value="1" label="裁判长" /><el-option :value="2" label="执裁裁判" /><el-option :value="3" label="编排员" /><el-option :value="4" label="检录员" /><el-option :value="5" label="志愿者" />
          </el-select>
        </el-form-item>
        <el-form-item label="桌号"><el-input-number v-model="wk.form.startTable" :min="1" :controls="false" style="width:52px" /> ~ <el-input-number v-model="wk.form.endTable" :min="1" :controls="false" style="width:52px" /></el-form-item>
        <el-form-item><el-button type="primary" @click="saveWorker">添加/保存</el-button></el-form-item>
      </el-form>
      <el-table :data="wk.list" size="small" max-height="320">
        <el-table-column prop="memberId" label="会员ID" width="76" align="center" />
        <el-table-column prop="name" label="姓名" width="110" />
        <el-table-column prop="phone" label="手机号" width="124" />
        <el-table-column label="角色" width="96"><template #default="{ row }">{{ WK_MAP[row.workType] || '工作人员' }}</template></el-table-column>
        <el-table-column prop="city" label="地区/备注" min-width="120" />
        <el-table-column label="负责桌号" width="110" align="center"><template #default="{ row }">{{ row.startTable || 1 }} ~ {{ row.endTable || 99 }} 桌</template></el-table-column>
        <el-table-column label="操作" width="80" align="center">
          <template #default="{ row }"><el-button v-if="hasPerm('gd:eventArrange:arrange')" link type="danger" @click="delWorker(row.id)">移除</el-button></template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 现场抽奖管理 -->
    <el-dialog v-model="lot.visible" title="现场抽奖管理（自动同步已签到选手与工作人员）" width="880px" :close-on-click-modal="false" draggable>
      <div class="kpi-row">
        <div class="kpi ok"><b>{{ lot.data.playerPoolCount || 0 }}</b><span>待抽选手</span></div>
        <div class="kpi"><b>{{ lot.data.workerPoolCount || 0 }}</b><span>待抽工作人员</span></div>
        <div class="kpi warn"><b>{{ lot.data.logs?.length || 0 }}</b><span>已中奖人数</span></div>
        <div class="spacer" />
        <el-button size="small" icon="Monitor" @click="openScreen('lottery')">打开抽奖大屏</el-button>
        <el-button v-if="hasPerm('gd:eventArrange:arrange')" size="small" plain type="danger" @click="resetLottery">重置抽奖记录</el-button>
      </div>
      <el-form v-if="hasPerm('gd:eventArrange:arrange')" inline size="small" class="wk-form">
        <el-form-item label="奖项"><el-input v-model="lot.form.title" placeholder="如 一等奖" style="width:110px" /></el-form-item>
        <el-form-item label="奖品"><el-input v-model="lot.form.prizeName" placeholder="如 山城约掼礼盒" style="width:170px" /></el-form-item>
        <el-form-item label="名额"><el-input-number v-model="lot.form.totalQty" :min="1" :max="200" style="width:92px" /></el-form-item>
        <el-form-item label="奖池">
          <el-select v-model="lot.form.poolScope" style="width:130px">
            <el-option :value="1" label="已签到选手" /><el-option :value="2" label="工作人员" /><el-option :value="3" label="全体人员" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" @click="saveLotteryItem">新增奖项</el-button></el-form-item>
      </el-form>
      <el-table :data="lot.data.items || []" size="small" style="margin-bottom:12px">
        <el-table-column prop="title" label="奖项" width="110" />
        <el-table-column prop="prizeName" label="奖品名称" min-width="180" />
        <el-table-column label="已抽/名额" width="100" align="center"><template #default="{ row }">{{ row.drawnQty || 0 }} / {{ row.totalQty }}</template></el-table-column>
        <el-table-column label="奖池范围" width="110"><template #default="{ row }">{{ { 1: '已签到选手', 2: '工作人员', 3: '全体人员' }[row.poolScope] || '选手' }}</template></el-table-column>
        <el-table-column label="操作" width="210" align="center">
          <template #default="{ row }">
            <el-button v-if="hasPerm('gd:eventArrange:arrange')" link type="primary" :disabled="(row.drawnQty || 0) >= row.totalQty" @click="drawLottery(row, 1)">抽 1 人</el-button>
            <el-button v-if="hasPerm('gd:eventArrange:arrange')" link type="success" :disabled="(row.drawnQty || 0) >= row.totalQty" @click="drawLottery(row, row.totalQty - (row.drawnQty || 0))">一次抽完</el-button>
            <el-button v-if="hasPerm('gd:eventArrange:arrange')" link type="danger" @click="delLotteryItem(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="sub" style="margin-bottom:6px">中奖名单（最新在前）</div>
      <el-table :data="lot.data.logs || []" size="small" max-height="200" empty-text="尚未抽奖">
        <el-table-column prop="itemTitle" label="奖项" width="100" />
        <el-table-column prop="prizeName" label="奖品" min-width="140" />
        <el-table-column prop="winnerName" label="中奖人" width="120" />
        <el-table-column prop="winnerRole" label="身份" width="90" />
        <el-table-column prop="winnerPhone" label="手机" width="116" />
        <el-table-column prop="unitName" label="单位/地区" min-width="120" />
      </el-table>
    </el-dialog>

    <!-- 手动调桌 -->
    <el-dialog v-model="swap.visible" title="手动调桌（同轮次）" width="520px" :close-on-click-modal="false">
      <el-form label-width="92px">
        <el-form-item label="调桌方式">
          <el-radio-group v-model="swap.mode">
            <el-radio value="tableNo">互换两桌桌号</el-radio>
            <el-radio value="sideB">交换两桌 B 方对手</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="第一张桌">
          <el-select v-model="swap.tableIdA" style="width:100%">
            <el-option v-for="t in board.tables || []" :key="t.id" :value="t.id" :label="`${t.tableNo}号桌：${t.namesA} vs ${t.namesB}`" />
          </el-select>
        </el-form-item>
        <el-form-item label="第二张桌">
          <el-select v-model="swap.tableIdB" style="width:100%">
            <el-option v-for="t in board.tables || []" :key="t.id" :value="t.id" :label="`${t.tableNo}号桌：${t.namesA} vs ${t.namesB}`" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="swap.visible = false">取消</el-button>
        <el-button type="primary" @click="doSwap">确认调桌</el-button>
      </template>
    </el-dialog>

    <!-- 桌牌二维码 -->
    <el-dialog v-model="qrVisible" :title="`第 ${round} 轮桌牌二维码（HMAC签名防串桌 · A4打印）`" width="860px" :close-on-click-modal="false" draggable>
      <div class="qrs" id="qr-print">
        <div v-for="t in board.tables?.filter(x => x.status !== 4)" :key="t.id" class="qr">
          <img :src="qrMap[t.id]" alt="" />
          <b>{{ t.tableNo }} 号桌</b>
          <span>{{ ev?.name }} · 第 {{ round }} 轮</span>
        </div>
      </div>
      <template #footer>
        <span class="sub" style="float:left;line-height:32px">打印后放在对应牌桌，赛后本桌选手用微信扫码录分</span>
        <el-button @click="qrVisible = false">关闭</el-button>
        <el-button type="primary" icon="Printer" @click="printQr">打印</el-button>
      </template>
    </el-dialog>

    <!-- 双二维码（选手入口 + 裁判工作台入口） -->
    <el-dialog v-model="dualQr.visible" title="赛事双二维码（选手报名/查桌 + 裁判手机工作台）" width="640px" :close-on-click-modal="false">
      <div class="dual-qrs">
        <div class="qr">
          <img :src="dualQr.player" alt="选手二维码" />
          <b>选手扫码入口</b>
          <span>报名签到 · 查桌位 · 实时榜</span>
          <code>{{ dualQr.playerUrl }}</code>
        </div>
        <div class="qr">
          <img :src="dualQr.referee" alt="裁判二维码" />
          <b>裁判工作台入口</b>
          <span>分桌录分 · 现场检录 · 下一轮编排</span>
          <code>{{ dualQr.refereeUrl }}</code>
        </div>
      </div>
      <template #footer><el-button type="primary" @click="dualQr.visible = false">完成</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import QRCode from 'qrcode'
import { del, get, post, put } from '@/api/request'
import { hasPerm } from '@/utils/perm'
import DictTag from '@/components/DictTag.vue'
import HelpTip from '@/components/HelpTip.vue'

const LEVELS = ['2', '3', '4', '5', '6', '7', '8', '9', '10', 'J', 'Q', 'K', 'A', 'A+']
const TYPES = [{ v: 1, l: '双上（6:0）' }, { v: 2, l: '头游+三游（5:1）' }, { v: 3, l: '头游+末游（4:2）' }]
const FMT_MAP = { 1: '积分编排赛', 2: '随机团团转', 3: '单循环(贝格尔)', 4: '双循环(贝格尔)', 5: '单败淘汰赛' }
const PEN_MAP = { 0: '正常', 1: '判负', 2: '弃权', 3: '犯规', 4: '轮空', 5: '违例', 6: '取消资格', 7: '警告' }
const WK_MAP = { 1: '裁判长', 2: '执裁裁判', 3: '编排员', 4: '检录员', 5: '志愿者' }
const TAG_OPTS = [{ v: 1, l: '新手场' }, { v: 2, l: '精英赛' }, { v: 3, l: '主题赛' }, { v: 4, l: '联谊赛' }, { v: 5, l: '企业定制' }]
const H5 = import.meta.env.VITE_H5_BASE || (location.port === '5173' ? location.origin.replace(':5173', ':5174') + '/h5/' : location.origin + '/h5/')

const route = useRoute()
const events = ref([]), eventId = ref(null), board = ref({}), round = ref(0), auto = ref(true), rankTab = ref('ind')
const qrVisible = ref(false), qrMap = ref({})
const ev = computed(() => board.value.event)
let timer = null

function lvScore(lv) { const i = LEVELS.indexOf(String(lv || '').toUpperCase()); return i < 0 ? 2 : i + 2 }

async function loadEvents() {
  events.value = (await get('/admin/gd/eventArrange/events')).data
  const q = Number(route.query.eventId)
  eventId.value = q || events.value.find(e => e.status === 1)?.id || events.value[0]?.id || null
  if (eventId.value) { round.value = 0; await load() }
}
async function load() {
  if (!eventId.value) return
  const r = await get(`/admin/gd/eventArrange/${eventId.value}/board`, { round: round.value || undefined })
  board.value = r.data
  round.value = r.data.round
}
function onEvent() { round.value = 0; load() }
function meta(t) {
  if (t.status === 4) return t.remark || '轮空'
  if (t.status === 3) return t.remark
  if (t.status === 2) return t.confirmName ? `${t.submitName} 录分 · ${t.confirmName} 确认` : (t.remark || '已确认')
  if (t.status === 1) return `${t.submitName || ''} 已录分，待对方确认`
  return '等待选手扫码录分'
}
async function next() {
  await ElMessageBox.confirm(`确认编排第 ${(ev.value.currentRound || 0) + 1} 轮？编排后将通知选手就位。`, '编排对阵', { type: 'info', closeOnClickModal: false })
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/next`)
  ElMessage.success(r.msg); round.value = r.data; load()
}
async function undo() {
  await ElMessageBox.confirm(`撤销第 ${ev.value.currentRound} 轮编排？仅在本轮尚未录入成绩时可撤销。`, '撤销本轮', { type: 'warning', closeOnClickModal: false })
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/undo`)
  ElMessage.success(r.msg); round.value = 0; load()
}
async function finish() {
  await ElMessageBox.confirm('结束赛事后将按当前榜单写入名次与积分（冠军 100%、亚军 70%、季军 50%、其余 20% 的冠军积分），并通知全部选手，不可撤销。', '结束并发放积分', { type: 'warning', confirmButtonText: '确认结束', closeOnClickModal: false })
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/finish`)
  ElMessage.success(r.msg); load(); loadEvents()
}
function openScreen(mode = 'board') { window.open(`${H5}#/screen/${eventId.value}${mode && mode !== 'board' ? '?mode=' + mode : ''}`, '_blank') }

async function onMore(cmd) {
  if (cmd === 'swap') openSwap()
  else if (cmd === 'lock') {
    const lock = ev.value.roundLocked !== 1
    const r = await post(`/admin/gd/eventArrange/${eventId.value}/lock?lock=${lock}`)
    ElMessage.success(r.msg); load()
  } else if (cmd === 'addTable') {
    await ElMessageBox.confirm('确认在当前轮次末尾临时增加 1 张空桌？', '临时加桌', { type: 'info' })
    const r = await post(`/admin/gd/eventArrange/${eventId.value}/table/add`, { roundNo: round.value || 1, remark: '临时加桌' })
    ElMessage.success(r.msg); load()
  } else if (cmd === 'pairRandom' || cmd === 'pairOrder') {
    const mode = cmd === 'pairRandom' ? 'random' : 'order'
    await ElMessageBox.confirm(`将未组队的单人报名按「${mode === 'random' ? '随机' : '报名顺序'}」两两自动配对组队，是否继续？`, '自动配对')
    const r = await post(`/admin/gd/eventArrange/${eventId.value}/auto-pair?mode=${mode}`)
    ElMessage.success(r.msg); load()
  } else if (cmd === 'conflicts') {
    const r = await get(`/admin/gd/eventArrange/${eventId.value}/conflicts`, { round: round.value })
    const hits = r.data || []
    if (!hits.length) ElMessage.success(`第 ${round.value} 轮未发现同单位对战冲突`)
    else ElMessageBox.alert(hits.map(h => `${h.tableNo}号桌（${h.unit}）：${h.namesA} vs ${h.namesB}`).join('\n'), `发现 ${hits.length} 桌同单位对战`, { customStyle: { whiteSpace: 'pre-wrap' } })
  } else if (cmd === 'paper') printPaperSheet()
  else if (cmd === 'qr') qrVisible.value = true
  else if (cmd === 'dualQr') openDualQr()
  else if (cmd === 'exportInd') exportCsv('ind')
  else if (cmd === 'exportTeam') exportCsv('team')
  else if (cmd === 'live') window.open(`${H5}#/event/${eventId.value}/live`, '_blank')
  else if (cmd === 'award') {
    const r = await post(`/admin/gd/award/auto/${eventId.value}`)
    ElMessage.success(r.msg || '发奖完成')
  }
}

async function removeTable(t) {
  await ElMessageBox.confirm(`确认删除第 ${t.roundNo} 轮 ${t.tableNo} 号桌？`, '删除桌次', { type: 'warning' })
  const r = await del(`/admin/gd/eventArrange/table/${t.id}`)
  ElMessage.success(r.msg); load()
}
async function unlockOne(t) {
  const r = await post(`/admin/gd/eventArrange/table/${t.id}/unlock`)
  ElMessage.success(r.msg); load()
}

// 裁判录分
const judge = reactive({
  visible: false, t: null, mode: 'level', deals: [], scoreA: 0, scoreB: 0,
  levelA: '2', levelB: '2', penaltyA: 0, penaltyB: 0,
  adjPointA: 0, adjPointB: 0, adjNetA: 0, adjNetB: 0,
  lock: true, remark: '', saving: false
})
const calc = computed(() => {
  if ([1, 2, 6].includes(judge.penaltyA) && judge.penaltyB === 0) return [2, 6]
  if ([1, 2, 6].includes(judge.penaltyB) && judge.penaltyA === 0) return [6, 2]
  if (judge.mode === 'level') return [lvScore(judge.levelA), lvScore(judge.levelB)]
  if (judge.mode === 'total') return [judge.scoreA || 0, judge.scoreB || 0]
  let a = 0, b = 0
  for (const d of judge.deals) { const w = 7 - d.t, l = d.t - 1; if (d.w === 'A') { a += w; b += l } else { b += w; a += l } }
  return [a, b]
})
function openJudge(t) {
  let deals = []
  try { deals = t.deals ? JSON.parse(t.deals) : [] } catch { deals = [] }
  const mode = t.levelA || t.levelB ? 'level' : (deals.length ? 'deals' : (t.scoreA != null ? 'total' : 'level'))
  Object.assign(judge, {
    visible: true, t, mode,
    deals: deals.length ? deals.map(d => ({ w: d.w, t: Number(d.t) })) : [{ w: 'A', t: 1 }],
    scoreA: t.scoreA || 0, scoreB: t.scoreB || 0,
    levelA: t.levelA || '6', levelB: t.levelB || '2',
    penaltyA: t.penaltyA || 0, penaltyB: t.penaltyB || 0,
    adjPointA: Number(t.adjPointA || 0), adjPointB: Number(t.adjPointB || 0),
    adjNetA: t.adjNetA || 0, adjNetB: t.adjNetB || 0,
    lock: true, remark: ''
  })
}
async function unlockInsideJudge() {
  const r = await post(`/admin/gd/eventArrange/table/${judge.t.id}/unlock`)
  ElMessage.success(r.msg)
  judge.t = { ...judge.t, locked: 0 }
  load()
}
async function saveJudge() {
  judge.saving = true
  try {
    const body = {
      penaltyA: judge.penaltyA, penaltyB: judge.penaltyB,
      adjPointA: judge.adjPointA, adjPointB: judge.adjPointB,
      adjNetA: judge.adjNetA, adjNetB: judge.adjNetB,
      lock: judge.lock, remark: judge.remark
    }
    const autoForfeit = ([1, 2, 6].includes(judge.penaltyA) && judge.penaltyB === 0) || ([1, 2, 6].includes(judge.penaltyB) && judge.penaltyA === 0)
    if (!autoForfeit) {
      if (judge.mode === 'level') { body.levelA = judge.levelA; body.levelB = judge.levelB }
      else if (judge.mode === 'deals') { body.deals = judge.deals }
      else { body.scoreA = judge.scoreA; body.scoreB = judge.scoreB }
    }
    const r = await put(`/admin/gd/eventArrange/table/${judge.t.id}`, body)
    ElMessage.success(r.msg); judge.visible = false; load()
  } finally { judge.saving = false }
}

// 规则设置
const setting = reactive({
  visible: false, playMode: 1, format: 1, totalRounds: 3, eventTag: 1,
  dealsPerRound: 9, roundMinutes: 50, avoidSameUnit: 0, byePoints: 2,
  byeCountWin: 0, allowRematch: 0, rankFactors: 'point,net,score,opponent,cumul,wins',
  teamTopN: 2, contactName: '', contactPhone: '', safetyNotice: ''
})
function openSetting() {
  const e = ev.value
  Object.assign(setting, {
    visible: true, playMode: e.playMode || (e.eventType === 1 ? 1 : 2), format: e.format || 1,
    totalRounds: e.totalRounds || 3, eventTag: e.eventTag || 1,
    dealsPerRound: e.dealsPerRound || 9, roundMinutes: e.roundMinutes || 50,
    avoidSameUnit: e.avoidSameUnit || 0, byePoints: Number(e.byePoints ?? 2),
    byeCountWin: e.byeCountWin || 0, allowRematch: e.allowRematch || 0,
    rankFactors: e.rankFactors || 'point,net,score,opponent,cumul,wins',
    teamTopN: e.teamTopN || 2, contactName: e.contactName || '',
    contactPhone: e.contactPhone || '', safetyNotice: e.safetyNotice || ''
  })
}
async function saveSetting() {
  const { visible, ...body } = setting
  const r = await put(`/admin/gd/eventArrange/${eventId.value}/setting`, body)
  ElMessage.success(r.msg); setting.visible = false; load()
}

// 检录排重
const ck = reactive({ visible: false, data: {}, kw: '', sel: [], dup: null })
const filteredTiles = computed(() => {
  const list = ck.data.tiles || []
  const k = ck.kw.trim().toLowerCase()
  if (!k) return list
  return list.filter(x => `${x.fixedNo} ${x.name} ${x.unitName}`.toLowerCase().includes(k))
})
async function loadCheckin() { ck.data = (await get(`/admin/gd/eventArrange/${eventId.value}/checkin`)).data }
async function openCheckin() { ck.dup = null; ck.sel = []; ck.visible = true; await loadCheckin() }
async function doBatchCheckin(flag) {
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/checkin/batch`, { signupIds: ck.sel, checkedIn: flag })
  ElMessage.success(r.msg); await loadCheckin(); load()
}
async function toggleSingleCheckin(row) {
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/checkin/batch`, { signupIds: [row.id], checkedIn: !row.checkedIn })
  ElMessage.success(r.msg); await loadCheckin(); load()
}
async function doAllCheckin(flag) {
  await ElMessageBox.confirm(flag ? '确认将所有有效报名一键标记为已签到？' : '确认取消全部签到状态？', '全员检录')
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/checkin/all?checkedIn=${flag}`)
  ElMessage.success(r.msg); await loadCheckin(); load()
}
async function checkDuplicates() {
  ck.dup = (await get(`/admin/gd/eventArrange/${eventId.value}/duplicates`)).data
}

// 工作人员
const wk = reactive({ visible: false, list: [], fromEventId: null, form: { memberId: null, name: '', phone: '', workType: 2, startTable: 1, endTable: 20 } })
async function loadWorkers() { wk.list = (await get(`/admin/gd/eventArrange/${eventId.value}/workers`)).data || [] }
async function openWorkers() { wk.visible = true; await loadWorkers() }
async function saveWorker() {
  if (!wk.form.name.trim()) return ElMessage.warning('请填写姓名')
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/workers`, { ...wk.form })
  ElMessage.success(r.msg); Object.assign(wk.form, { memberId: null, name: '', phone: '' }); loadWorkers()
}
async function delWorker(id) {
  await del(`/admin/gd/eventArrange/workers/${id}`); ElMessage.success('已移除'); loadWorkers()
}
async function pullHistoryWorkers() {
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/workers/pull?fromEventId=${wk.fromEventId}`)
  ElMessage.success(r.msg); loadWorkers()
}

// 现场抽奖
const lot = reactive({ visible: false, data: {}, form: { title: '', prizeName: '', totalQty: 1, poolScope: 1 } })
async function loadLottery() { lot.data = (await get(`/admin/gd/eventArrange/${eventId.value}/lottery`)).data || {} }
async function openLottery() { lot.visible = true; await loadLottery() }
async function saveLotteryItem() {
  if (!lot.form.title.trim() || !lot.form.prizeName.trim()) return ElMessage.warning('请填写奖项与奖品')
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/lottery/items`, { ...lot.form })
  ElMessage.success(r.msg); Object.assign(lot.form, { title: '', prizeName: '', totalQty: 1 }); loadLottery()
}
async function delLotteryItem(id) {
  await del(`/admin/gd/eventArrange/lottery/items/${id}`); ElMessage.success('已删除'); loadLottery()
}
async function drawLottery(row, count) {
  const r = await post(`/admin/gd/eventArrange/${eventId.value}/lottery/draw?itemId=${row.id}&count=${count}`)
  const ws = r.data || []
  ElMessage.success(`恭喜 ${ws.map(w => w.winnerName).join('、')} 获得 ${row.title}！`)
  loadLottery()
}
async function resetLottery() {
  await ElMessageBox.confirm('确定清空本场所有抽奖记录并恢复奖项余量？', '重置抽奖', { type: 'warning' })
  await del(`/admin/gd/eventArrange/${eventId.value}/lottery/logs`); ElMessage.success('已重置'); loadLottery()
}

// 手动调桌
const swap = reactive({ visible: false, mode: 'tableNo', tableIdA: null, tableIdB: null })
function openSwap() {
  const ts = board.value.tables || []
  Object.assign(swap, { visible: true, mode: 'tableNo', tableIdA: ts[0]?.id || null, tableIdB: ts[1]?.id || null })
}
async function doSwap() {
  const r = await put('/admin/gd/eventArrange/swap', { tableIdA: swap.tableIdA, tableIdB: swap.tableIdB, mode: swap.mode })
  ElMessage.success(r.msg); swap.visible = false; load()
}

// 二维码 & A4 纸质双签字记录表
watch(qrVisible, async v => {
  if (!v) return
  const m = {}
  for (const t of board.value.tables || []) {
    const sig = board.value.tableSigs?.[t.id] || ''
    m[t.id] = await QRCode.toDataURL(`${H5}#/event/table/${t.id}${sig ? '?sig=' + sig : ''}`, { width: 220, margin: 1 })
  }
  qrMap.value = m
})
function printQr() {
  const w = window.open('', '_blank')
  w.document.write(`<html><head><title>桌牌二维码</title><style>body{font-family:sans-serif}.qrs{display:flex;flex-wrap:wrap;gap:24px}.qr{width:240px;text-align:center;border:1px dashed #999;padding:12px;display:flex;flex-direction:column;gap:4px}b{font-size:22px}</style></head><body>${document.getElementById('qr-print').outerHTML}</body></html>`)
  w.document.close(); w.focus(); setTimeout(() => w.print(), 300)
}
const dualQr = reactive({ visible: false, player: '', referee: '', playerUrl: '', refereeUrl: '' })
async function openDualQr() {
  dualQr.playerUrl = `${H5}#/event/${eventId.value}`
  dualQr.refereeUrl = `${H5}#/mine/referee?eventId=${eventId.value}`
  dualQr.player = await QRCode.toDataURL(dualQr.playerUrl, { width: 240, margin: 1 })
  dualQr.referee = await QRCode.toDataURL(dualQr.refereeUrl, { width: 240, margin: 1 })
  dualQr.visible = true
}
function esc(s) { return String(s || '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c])) }
function exportCsv(kind) {
  const csvCell = v => `"${String(v ?? '').replace(/"/g, '""')}"`
  let headers, rows, suffix
  if (kind === 'team') {
    headers = ['名次', '单位/俱乐部', '计入/总对数', '总场分', '总级差', '总升级数', '总对手分', '计入选手明细']
    rows = (board.value.teamStandings || []).map(r => [r.rank, r.unitName, `${r.counted}/${r.pairCount}`, r.point, r.net, r.score, r.opponent, r.detail])
    suffix = '团体榜'
  } else {
    headers = ['名次', '编号', '选手/搭档', '所属单位', '场分', '级差分', '升级数', '对手分', '累计分', '胜轮', '已赛轮', '场分微调', '级差微调']
    rows = (board.value.standings || []).map(r => [r.rank, r.fixedNo, r.name, r.unitName, r.point, r.net, r.score, r.opponent, r.cumul, r.wins, r.played, r.adjPoint, r.adjNet])
    suffix = '6因子总榜'
  }
  const content = '\uFEFF' + [headers, ...rows].map(line => line.map(csvCell).join(',')).join('\r\n')
  const blob = new Blob([content], { type: 'text/csv;charset=utf-8;' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = `${ev.value?.name || '赛事'}_${suffix}_第${round.value || 0}轮.csv`
  a.click()
  setTimeout(() => URL.revokeObjectURL(a.href), 1000)
  ElMessage.success(`已导出${suffix} CSV`)
}
function printPaperSheet() {
  const deals = Math.min(18, Math.max(4, Number(ev.value?.dealsPerRound || 9)))
  const cols = Array.from({ length: deals }, (_, i) => `<th>第${i + 1}副</th>`).join('')
  const blanks = Array.from({ length: deals }, () => '<td>&nbsp;</td>').join('')
  const today = new Date().toLocaleDateString('zh-CN')
  const sheets = (board.value.tables || []).filter(t => t.status !== 4).map(t => `
    <div class="sheet">
      <div class="sh-h">
        <div><b>山城约掼 · ${esc(ev.value?.name)}</b></div>
        <div>第 <b>${round.value}</b> 轮 · <b>${t.tableNo}</b> 号桌 · 日期：${today}</div>
      </div>
      <div class="hint">填写说明：记录每副结束后的当前级数，<b>打过A请填 A+</b>；限时 ${ev.value?.roundMinutes || 50} 分钟 / ${deals} 副；弃权/判负请勾选并由裁判签字。</div>
      <table>
        <thead><tr><th style="width:155px">方位 / 选手</th>${cols}<th style="width:62px">终局级数</th><th style="width:52px">场分</th><th style="width:56px">异常</th></tr></thead>
        <tbody>
          <tr><td class="nm"><b>东西(A)：</b>${esc(t.namesA)}</td>${blanks}<td></td><td></td><td>□弃 □罚</td></tr>
          <tr><td class="nm"><b>南北(B)：</b>${esc(t.namesB)}</td>${blanks}<td></td><td></td><td>□弃 □罚</td></tr>
        </tbody>
      </table>
      <div class="signs">
        <span>东西(A)选手签字：______________</span>
        <span>南北(B)选手签字：______________</span>
        <span>执裁裁判签字：______________</span>
      </div>
    </div>`).join('')
  const w = window.open('', '_blank')
  w.document.write(`<html><head><title>纸质比赛记录表</title><style>
    @page{size:A4 portrait;margin:10mm}
    body{font-family:"Microsoft YaHei",sans-serif;color:#111;margin:0}
    .sheet{border:1.5px solid #222;border-radius:6px;padding:10px 12px;margin-bottom:14px;page-break-inside:avoid}
    .sh-h{display:flex;justify-content:space-between;font-size:14px;margin-bottom:4px}
    .hint{font-size:11px;color:#444;margin-bottom:6px}
    table{width:100%;border-collapse:collapse;font-size:12px}
    th,td{border:1px solid #444;padding:6px 4px;text-align:center}
    td.nm{text-align:left;padding-left:6px}
    .signs{display:flex;justify-content:space-between;margin-top:12px;font-size:12px}
  </style></head><body>${sheets}</body></html>`)
  w.document.close(); w.focus(); setTimeout(() => w.print(), 300)
}

onMounted(() => {
  loadEvents()
  timer = setInterval(() => { if (auto.value && !judge.visible && !qrVisible.value && !ck.visible && !wk.visible && !lot.visible && ev.value?.status === 1) load() }, 15000)
})
onBeforeUnmount(() => clearInterval(timer))
</script>

<style scoped>
.arr { height: 100%; display: flex; flex-direction: column; gap: 10px; min-height: 0; }
.bar { display: flex; align-items: center; gap: 8px; padding: 10px 14px; flex-wrap: wrap; flex-shrink: 0; }
.bar .spacer, .kpi-row .spacer, .tool-inline .spacer { flex: 1; }
.chips { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
.chip { background: var(--el-fill-color-light); border-radius: 6px; padding: 2px 8px; font-size: 12px; color: var(--gd-text-2); }
.opt-st { float: right; }
.main { flex: 1; min-height: 0; display: flex; gap: 10px; }
.panel { flex: 1; min-width: 0; padding: 10px 12px; display: flex; flex-direction: column; min-height: 0; }
.panel.grow2 { flex: 1.9; }
.panel.grow1 { flex: 1.25; }
.ph { font-weight: 600; margin-bottom: 8px; display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.sub { font-weight: 400; font-size: 12px; color: var(--gd-text-2); display: inline-flex; align-items: center; gap: 4px; }
.tables { flex: 1; min-height: 0; overflow: auto; display: grid; grid-template-columns: repeat(auto-fill, minmax(252px, 1fr)); gap: 10px; align-content: start; }
.tb { border: 1px solid var(--gd-border); border-radius: 10px; padding: 10px 12px; display: flex; flex-direction: column; gap: 7px; border-left: 4px solid #8e8e93; }
.tb.s1 { border-left-color: #ff9500; } .tb.s2 { border-left-color: #34c759; } .tb.s3 { border-left-color: #ff3b30; } .tb.s4 { opacity: .75; }
.tb.locked { background: rgba(142, 142, 147, .04); }
.tb-h, .tb-title, .tb-tags, .tb-ops { display: flex; justify-content: space-between; align-items: center; gap: 4px; }
.vs { display: flex; flex-direction: column; gap: 5px; }
.side { display: flex; justify-content: space-between; align-items: center; background: var(--el-fill-color-light); border-radius: 8px; padding: 5px 10px; }
.side .nm { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 13px; }
.sc-box { display: inline-flex; align-items: baseline; gap: 5px; flex-shrink: 0; }
.lv { font-style: normal; font-size: 11px; color: #b91c1c; background: rgba(185, 28, 28, .08); padding: 0 5px; border-radius: 4px; }
.side .sc { font-size: 19px; font-weight: 700; min-width: 24px; text-align: right; }
.side.win { background: rgba(52, 199, 89, .12); }
.side.win .sc { color: #34c759; }
.tb-f { display: flex; justify-content: space-between; align-items: center; gap: 6px; }
.meta { font-size: 11.5px; color: var(--gd-text-2); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.u-sub { font-size: 11px; color: var(--gd-text-2); line-height: 1.25; }
.no { display: inline-flex; width: 22px; height: 22px; border-radius: 6px; align-items: center; justify-content: center; font-weight: 700; font-size: 12px; background: var(--el-fill-color); }
.n1 { background: #c81e1e; color: #fff; } .n2 { background: #e07a00; color: #fff; } .n3 { background: #d4a017; color: #fff; }
.empty { flex: 1; display: flex; align-items: center; justify-content: center; }
.jvs { display: flex; justify-content: space-between; align-items: center; background: var(--el-fill-color-light); border-radius: 8px; padding: 10px 14px; }
.jvs b { font-size: 24px; color: #c81e1e; }
.jbar { display: flex; justify-content: space-between; align-items: center; margin: 10px 0; }
.lv-row, .pen-row { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; flex-wrap: wrap; }
.lv-lbl { font-size: 12.5px; color: var(--gd-text-2); min-width: 72px; }
.lv-grid { display: flex; gap: 5px; flex-wrap: wrap; }
.lv-btn { min-width: 34px; height: 30px; border: 1px solid var(--gd-border); border-radius: 6px; background: #fff; cursor: pointer; font-weight: 600; font-size: 12.5px; color: #1f2937; transition: all .12s; }
.lv-btn.on { background: #c81e1e; color: #fff; border-color: #c81e1e; }
.deal { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.di { width: 52px; color: var(--gd-text-2); font-size: 13px; }
.pen-box { display: flex; flex-direction: column; gap: 6px; }
.adj-grid { display: flex; flex-wrap: wrap; gap: 12px; font-size: 12.5px; color: var(--gd-text-2); margin-top: 4px; }
.kpi-row { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; flex-wrap: wrap; }
.kpi { background: var(--el-fill-color-light); border-radius: 8px; padding: 6px 14px; text-align: center; min-width: 74px; }
.kpi b { display: block; font-size: 18px; }
.kpi span { font-size: 11px; color: var(--gd-text-2); }
.kpi.ok b { color: #16a34a; }
.kpi.warn b { color: #d97706; }
.dup-box { background: rgba(245, 158, 11, .08); border: 1px solid rgba(245, 158, 11, .35); border-radius: 8px; padding: 8px 12px; margin-bottom: 10px; font-size: 12px; }
.dup-line { margin-top: 4px; color: #92400e; }
.tool-inline { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; flex-wrap: wrap; }
.wk-form { background: var(--el-fill-color-light); padding: 10px 10px 0; border-radius: 8px; margin-bottom: 10px; }
.qrs { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.dual-qrs { display: grid; grid-template-columns: repeat(2, 1fr); gap: 20px; }
.qr { border: 1px dashed var(--gd-border); border-radius: 10px; padding: 14px; display: flex; flex-direction: column; align-items: center; gap: 6px; }
.qr img { width: 180px; height: 180px; }
.qr span { font-size: 12px; color: var(--gd-text-2); }
.qr code { font-size: 11px; color: #64748b; word-break: break-all; text-align: center; }
</style>
