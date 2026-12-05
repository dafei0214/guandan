package com.guandan.biz;

import com.guandan.biz.app.*;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.GdEventSignupMapper;
import com.guandan.biz.mapper.GdEventWorkerMapper;
import com.guandan.biz.service.*;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * v2.9 专业办赛引擎、移动端裁判工作台与三大参考截图聚合接口集成测试（全部 @Transactional 自动回滚）。
 */
@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "guandan.storage.type=local",
        "guandan.db.auto-init=false"
})
class V29IntegrationTest {

    @Autowired private EventProService proService;
    @Autowired private EventArrangeService arrangeService;
    @Autowired private AppRefereeController refereeController;
    @Autowired private AppV25Controller appV25Controller;
    @Autowired private AppShopController appShopController;
    @Autowired private AppMineController appMineController;
    @Autowired private AppEventController appEventController;
    @Autowired private GdEventSignupMapper signupMapper;
    @Autowired private GdEventWorkerMapper workerMapper;
    @Autowired private GdEventLotteryItemService lotteryItemService;

    @AfterEach
    void clearCtx() {
        SecurityUtils.clear();
    }

    private void loginApp(long memberId, String name) {
        LoginUser u = new LoginUser();
        u.setUserId(memberId);
        u.setUserType(LoginUser.TYPE_APP);
        u.setUsername("m" + memberId);
        u.setNickname(name);
        SecurityUtils.set(u);
    }

    @Test
    void copyEventAndLockAndTempTable() {
        GdEvent copied = proService.copyEvent(5L, "山城约掼v2.9测试复制赛");
        assertNotNull(copied.getId());
        assertEquals("山城约掼v2.9测试复制赛", copied.getName());
        assertEquals(0, copied.getSignupCount());
        assertEquals(0, copied.getCurrentRound());
        assertEquals(0, copied.getStatus());

        // 临时加桌 + 锁定后禁止删桌 + 解锁后成功删桌
        GdEventTable temp = proService.addTempTable(copied.getId(), 1, "", "", "测试加桌");
        assertNotNull(temp.getId());
        assertEquals(1, proService.toggleRoundLock(copied.getId(), true));
        assertThrows(BizException.class, () -> proService.deleteTempTable(temp.getId()));
        assertEquals(0, proService.toggleRoundLock(copied.getId(), false));
        proService.deleteTempTable(temp.getId());
    }

    @Test
    void proJudgeLevelsForfeitLockAndStandings() {
        GdEvent copied = proService.copyEvent(5L, "v2.9判罚与6因子测试赛");
        // 创建 2 条有效报名（同单位用于测试冲突与团体榜）
        GdEventSignup s1 = new GdEventSignup();
        s1.setEventId(copied.getId()); s1.setMemberId(1L); s1.setPhone("13800000001");
        s1.setStatus(0); s1.setUnitName("渝中掼牌俱乐部"); s1.setFixedNo("T001"); s1.setRankCertNo("CERT-DUP-1");
        signupMapper.insert(s1);
        GdEventSignup s2 = new GdEventSignup();
        s2.setEventId(copied.getId()); s2.setMemberId(2L); s2.setPhone("13800000002");
        s2.setStatus(0); s2.setUnitName("渝中掼牌俱乐部"); s2.setFixedNo("T002"); s2.setRankCertNo("CERT-DUP-1");
        signupMapper.insert(s2);

        // 排重检测（段位号重复）
        Map<String, Object> dups = proService.findDuplicates(copied.getId());
        assertEquals(1, ((List<?>) dups.get("dupCerts")).size());

        // 加桌并检测同单位冲突
        GdEventTable tb = proService.addTempTable(copied.getId(), 1, String.valueOf(s1.getId()), String.valueOf(s2.getId()), "测试对阵");
        List<Map<String, Object>> conflicts = proService.sameUnitConflicts(copied.getId(), 1);
        assertEquals(1, conflicts.size());

        // 弃权自动 6:2 + 锁定
        GdEventTable judged = proService.proJudge(tb.getId(), null, null, null, null, null,
                0, 2, new BigDecimal("0.5"), BigDecimal.ZERO, 1, 0, true, "B方迟到弃权", "测试裁判");
        assertEquals(6, judged.getScoreA());
        assertEquals(2, judged.getScoreB());
        assertEquals(1, judged.getLocked());

        // 已锁定桌再次录分应被拦截
        assertThrows(BizException.class, () -> proService.proJudge(tb.getId(), null, 10, 5, null, null,
                0, 0, null, null, null, null, true, "重复改判", "测试裁判"));

        // 解锁后按 2~A+ 级数快选改判（A+ -> 15, K -> 13）
        proService.unlockTable(tb.getId());
        GdEventTable reJudged = proService.proJudge(tb.getId(), null, null, null, "A+", "K",
                0, 0, BigDecimal.ZERO, BigDecimal.ZERO, 0, 0, true, "复核改判", "测试裁判");
        assertEquals(15, reJudged.getScoreA());
        assertEquals(13, reJudged.getScoreB());

        // 6 因子总榜 + 团体榜
        List<Map<String, Object>> standings = proService.proStandings(copied);
        assertEquals(2, standings.size());
        assertEquals(s1.getId(), standings.get(0).get("signupId"));
        assertTrue(standings.get(0).containsKey("opponent"));
        assertTrue(standings.get(0).containsKey("cumul"));

        List<Map<String, Object>> teamSt = proService.teamStandings(copied);
        assertEquals(1, teamSt.size());
        assertEquals("渝中掼牌俱乐部", teamSt.get(0).get("unitName"));
    }

    @Test
    void checkinWallPullWorkersAndLotteryDraw() {
        GdEvent copied = proService.copyEvent(5L, "v2.9签到与抽奖测试赛");
        GdEventSignup s1 = new GdEventSignup();
        s1.setEventId(copied.getId()); s1.setMemberId(1L); s1.setPhone("13811112222"); s1.setStatus(0); s1.setCheckedIn(0);
        signupMapper.insert(s1);

        assertEquals(1, proService.allCheckin(copied.getId(), true));
        Map<String, Object> wall = proService.checkinWall(copied.getId());
        assertEquals(1L, ((Number) wall.get("checkedIn")).longValue());
        assertEquals(100.0, ((Number) wall.get("rate")).doubleValue());

        // 拉取历史赛事 #5 工作人员
        int pulled = proService.pullWorkers(copied.getId(), 5L);
        assertTrue(pulled >= 1);

        // 创建奖项并抽取
        GdEventLotteryItem item = new GdEventLotteryItem();
        item.setEventId(copied.getId()); item.setTitle("特等奖"); item.setPrizeName("山城礼盒");
        item.setTotalQty(1); item.setDrawnQty(0); item.setPoolScope(1);
        lotteryItemService.save(item);
        List<GdEventLotteryLog> winners = proService.drawLottery(copied.getId(), item.getId(), 1);
        assertEquals(1, winners.size());
        assertThrows(BizException.class, () -> proService.drawLottery(copied.getId(), item.getId(), 1));
    }

    @Test
    void mobileRefereeTableRangeAndPublicScreens() {
        // 公开大屏接口无需登录
        assertEquals(200, refereeController.checkinWall(5L).getCode());
        assertEquals(200, refereeController.lotteryScreen(5L).getCode());
        assertEquals(200, refereeController.proStandings(5L).getCode());
        R<List<GdEventResource>> res = refereeController.resources();
        assertEquals(200, res.getCode());
        assertTrue(res.getData().size() >= 8);

        // 限制分桌范围越权校验（临时赛事 + 仅授权 member#3 负责 1~1 桌，尝试判第 2 桌抛 403）
        GdEvent copied = proService.copyEvent(5L, "v2.9裁判分桌越权测试");
        GdEventTable t1 = proService.addTempTable(copied.getId(), 1, "1", "2", "桌1");
        GdEventTable t2 = proService.addTempTable(copied.getId(), 1, "3", "4", "桌2");
        GdEventWorker w = new GdEventWorker();
        w.setEventId(copied.getId()); w.setMemberId(3L); w.setName("分区裁判");
        w.setWorkType(2); w.setStartTable(1); w.setEndTable(1);
        workerMapper.insert(w);

        loginApp(3L, "分区裁判");
        Map<String, Object> bd = refereeController.board(copied.getId(), 1).getData();
        assertEquals(1, ((List<?>) bd.get("tables")).size());

        AppRefereeController.MobileJudgeBody jb = new AppRefereeController.MobileJudgeBody();
        jb.setLevelA("8"); jb.setLevelB("5"); jb.setLock(true);
        assertEquals(200, refereeController.judge(t1.getId(), jb).getCode());
        BizException ex = assertThrows(BizException.class, () -> refereeController.judge(t2.getId(), jb));
        assertEquals(403, ex.getCode());

        // 非该赛事工作人员访问应 403
        loginApp(999999L, "路人");
        BizException ex2 = assertThrows(BizException.class, () -> refereeController.board(copied.getId(), 1));
        assertEquals(403, ex2.getCode());
    }

    @Test
    void screenshotApisOrgRankingShopBeansMineInfo() {
        // 截图1：俱乐部详情返回三维战绩榜 ranking + 套餐商品 packages
        R<Map<String, Object>> orgR = appV25Controller.orgDetail(1L);
        assertEquals(200, orgR.getCode());
        assertNotNull(orgR.getData().get("ranking"));
        assertNotNull(orgR.getData().get("packages"));

        // 截图2：商城首页返回 12 分类 + beanRate + memberBeans
        loginApp(1L, "测试会员1");
        R<Map<String, Object>> shopR = appShopController.home();
        assertEquals(200, shopR.getCode());
        assertTrue(((List<?>) shopR.getData().get("categories")).size() >= 12);
        assertNotNull(shopR.getData().get("beanRate"));
        assertNotNull(shopR.getData().get("memberBeans"));

        // 截图3：我的主页返回 inviteBannerBeans / refereeCount / orgCount / isMerchant
        R<Map<String, Object>> mineR = appMineController.info();
        assertEquals(200, mineR.getCode());
        assertNotNull(mineR.getData().get("inviteBannerBeans"));
        assertTrue(((Number) mineR.getData().get("refereeCount")).longValue() >= 1);
        assertNotNull(mineR.getData().get("isMerchant"));

        // 赛事分级标签筛选
        assertEquals(200, appEventController.events(1L, 10L, null, 1).getCode());
    }
}
