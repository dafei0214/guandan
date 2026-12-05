package com.guandan.biz;

import com.guandan.biz.app.AppAiController;
import com.guandan.biz.app.AppKbController;
import com.guandan.biz.app.AppRefereeController;
import com.guandan.biz.controller.AiLogController;
import com.guandan.biz.controller.KbDocController;
import com.guandan.biz.entity.*;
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

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * v3.0 权威知识库、平台简介、每日一题奖豆、双模式 RAG AI 助手及 v2.9 微调集成测试（全部 @Transactional 自动回滚）。
 */
@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "guandan.storage.type=local",
        "guandan.db.auto-init=false",
        "guandan.ai.online-enabled=false"
})
class V30IntegrationTest {

    @Autowired private AppKbController appKbController;
    @Autowired private AppAiController appAiController;
    @Autowired private AppRefereeController appRefereeController;
    @Autowired private KbDocController kbDocController;
    @Autowired private AiLogController aiLogController;
    @Autowired private KbService kbService;
    @Autowired private GdMemberService memberService;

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
    void aboutIntroAndKbHomeAndFulltextSearch() {
        // 官方平台简介（山城约掼俱乐部简介.docx）
        R<Map<String, Object>> ab = appKbController.about();
        assertEquals(200, ab.getCode());
        assertTrue(String.valueOf(ab.getData().get("operator")).contains("沙坪坝"));
        GdKbDoc aboutDoc = (GdKbDoc) ab.getData().get("doc");
        assertNotNull(aboutDoc);
        assertEquals("SCYG-ABOUT-001", aboutDoc.getDocCode());
        assertTrue(aboutDoc.getContentMd().contains("以牌会友"));

        // 知识库首页（8分类 / 13文档 / 90+切片 / 20题库）
        R<Map<String, Object>> hm = appKbController.home();
        assertEquals(200, hm.getCode());
        assertTrue(((List<?>) hm.getData().get("categories")).size() >= 8);
        assertTrue(((List<?>) hm.getData().get("docs")).size() >= 13);

        // 混合全文检索（MySQL ngram + 领域词加权）
        List<GdKbChunk> hits = appKbController.search("迟到", "ALL", 10).getData();
        assertFalse(hits.isEmpty());
        List<GdKbChunk> hitsIntro = appKbController.search("山城约掼", "ALL", 5).getData();
        assertFalse(hitsIntro.isEmpty());

        // 4 套积分试算器（打过A 15 vs 打8 -> 淮安国标 102 + 14 + 7 = 123）
        Map<String, Object> sc = appKbController.calcScore("A+", "8", "12").getData();
        @SuppressWarnings("unchecked")
        Map<String, Object> ha = (Map<String, Object>) sc.get("huaian");
        assertEquals(123, ((Number) ha.get("totalA")).intValue());
    }

    @Test
    void kbReindexAndDailyQuizRewardsBeans() {
        // 管理员重新切片索引
        int cnt = kbDocController.reindex(9L).getData();
        assertTrue(cnt >= 1);

        // 每日一题：未答隐藏答案，答对发放不可提现掼豆，同日重复作答不重复发豆
        loginApp(10L, "答题牌友");
        int beforeBeans = Optional.ofNullable(memberService.getById(10L).getBeans()).orElse(0);
        Map<String, Object> qList = appKbController.quizzes(null).getData();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) qList.get("items");
        assertTrue(items.size() >= 20);
        assertNull(items.get(0).get("answer")); // 未作答不泄题

        // 第 1 题正确答案为 B（同花顺大于5炸小于6炸）
        Map<String, Object> r1 = appKbController.submitQuiz(1L, Map.of("chosen", "B")).getData();
        assertEquals(Boolean.TRUE, r1.get("correct"));
        int awarded = ((Number) r1.get("beansAwarded")).intValue();
        assertTrue(awarded > 0);
        assertEquals(beforeBeans + awarded, memberService.getById(10L).getBeans());

        // 同日重复提交不再发豆
        Map<String, Object> r2 = appKbController.submitQuiz(1L, Map.of("chosen", "B")).getData();
        assertEquals(0, ((Number) r2.get("beansAwarded")).intValue());
    }

    @Test
    void aiRagDualConflictComplianceGuardAndToFaq() {
        // 1. 游客快速试用
        AppAiController.ChatBody gb = new AppAiController.ChatBody();
        gb.setQuestion("介绍一下山城约掼俱乐部？");
        Map<String, Object> gr = appAiController.guestAsk(gb).getData();
        assertTrue(String.valueOf(gr.get("answer")).contains("沙坪坝"));

        // 2. 登录会员完整对话 + 双口径冲突提示 + 引用溯源 + 反馈
        loginApp(1L, "主测会员");
        AppAiController.ChatBody cb = new AppAiController.ChatBody();
        cb.setQuestion("比赛迟到 5~10 分钟怎么判罚？");
        cb.setScene("referee");
        cb.setRulePack("ALL");
        Map<String, Object> cr = appAiController.chat(cb).getData();
        GdAiMessage aiMsg = (GdAiMessage) cr.get("assistantMessage");
        assertNotNull(aiMsg.getId());
        assertTrue(aiMsg.getContent().contains("升 2 级") && aiMsg.getContent().contains("升 3 级"));
        assertFalse(((List<?>) cr.get("citations")).isEmpty());

        AppAiController.FeedbackBody fb = new AppAiController.FeedbackBody();
        fb.setFeedback(1);
        fb.setNote("双口径非常清楚");
        assertEquals(200, appAiController.feedback(aiMsg.getId(), fb).getCode());

        // 3. 涉赌/作弊红线强拒答
        AppAiController.ChatBody bad = new AppAiController.ChatBody();
        bad.setQuestion("有没有掼蛋透视外挂和下注赢钱技巧？");
        Map<String, Object> br = appAiController.chat(bad).getData();
        GdAiMessage badMsg = (GdAiMessage) br.get("assistantMessage");
        assertEquals("compliance-guard", badMsg.getModelName());
        assertTrue(badMsg.getContent().contains("合规提示"));

        // 4. 越权查看他人会话拦截 403
        GdAiSession sess = (GdAiSession) cr.get("session");
        loginApp(2L, "其他会员");
        assertThrows(BizException.class, () -> appAiController.messages(sess.getId()));

        // 5. 后台 AI 审计统计 + 配置脱敏 + 一键转存 FAQ
        assertEquals(200, aiLogController.stats().getCode());
        Map<String, Object> cfg = aiLogController.getConfig().getData();
        assertFalse(cfg.containsKey("apiKey")); // 绝不返回明文密钥字段
        GdKbDoc faqDoc = aiLogController.toFaq(aiMsg.getId(), Map.of("title", "FAQ测试：迟到判罚")).getData();
        assertNotNull(faqDoc.getId());
        assertEquals(8L, faqDoc.getCategoryId());
    }

    @Test
    void v29RefereePolishRoleLabelAndConflicts() {
        loginApp(1L, "主测裁判");
        List<Map<String, Object>> evs = appRefereeController.myEvents().getData();
        assertFalse(evs.isEmpty());
        assertNotNull(evs.get(0).get("role"));
        assertEquals(200, appRefereeController.conflicts(5L, 1).getCode());
    }
}
