package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * v3.0 掼蛋 AI 知识助手（双模式 RAG 智能问答）：
 * - 在线模式：gd.ai.provider=openai_compat 且配置 gd.ai.apiKey 时，调用兼容 OpenAI 协议的大模型（DeepSeek/通义千问/Gemini），失败自动降级本地 RAG
 * - 离线模式（默认零成本开箱即用）：MySQL 8 ngram 全文检索 + 领域热词重排 + 4 处跨文档冲突双口径解析 + 强溯源引用卡片
 * - 合规护栏：涉赌/现金彩头/作弊外挂强拒答 + 分级日配额 + 生成声明 + 👍👎质量闭环
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAssistantService {
    private static final List<String> RED_LINE = List.of(
            "下注", "押注", "赌注", "赌博", "博彩", "筹码", "彩头", "彩金", "赢钱", "输钱", "抽水", "庄家",
            "提现", "返现", "换钱", "外挂", "透视", "作弊器", "记牌器破解", "出老千", "打伙牌作弊"
    );
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    private final GdAiSessionMapper sessionMapper;
    private final GdAiMessageMapper msgMapper;
    private final GdMemberCardMapper cardMapper;
    private final GdEventWorkerMapper workerMapper;
    private final GdKbDocMapper docMapper;
    private final KbService kbService;
    private final ComplianceService complianceService;
    private final ConfigService configService;
    private final ObjectMapper objectMapper;

    /** 单测可通过 guandan.ai.online-enabled=false 锁定离线确定性 RAG，避免消耗线上算力积分 */
    @Value("${guandan.ai.online-enabled:true}")
    private boolean onlineEnabled = true;

    private record LlmResult(String content, String modelUsed, String requestId) {}

    public List<Map<String, Object>> hotQuestions() {
        return List.of(
                Map.of("scene", "general", "q", "介绍一下山城约掼俱乐部？"),
                Map.of("scene", "referee", "q", "比赛迟到 5~10 分钟怎么判罚？"),
                Map.of("scene", "referee", "q", "贡错牌了，对手已跟牌和未跟牌分别怎么判？"),
                Map.of("scene", "referee", "q", "单局累计违规几次直接判负？申诉时限是多久？"),
                Map.of("scene", "general", "q", "同花顺和 5 炸、6 炸哪个大？红心逢人配怎么用？"),
                Map.of("scene", "coach", "q", "什么是唐氏 3W 炸弹原则和八大经典口诀？"),
                Map.of("scene", "rank", "q", "淮安国标精细积分怎么算？过 A 是多少分？"),
                Map.of("scene", "rank", "q", "GB-GP-2026-003 个人与团体等级分几级？江湖名号能印证书吗？"),
                Map.of("scene", "coach", "q", "国际准导师 3T 教学法指什么？教练分几个等级？"),
                Map.of("scene", "guide", "q", "瑞士制轮空记多少场分？如何在手机上使用裁判工作台？")
        );
    }

    /** 计算当前会员今日 AI 配额与已用次数 */
    public Map<String, Object> quota(Long memberId) {
        int freeQ = (int) configService.getLong("gd.ai.dailyQuotaFree", 15L);
        int vipQ = (int) configService.getLong("gd.ai.dailyQuotaVip", 60L);
        int refQ = (int) configService.getLong("gd.ai.dailyQuotaRef", 120L);
        int limit = freeQ;
        String tier = "普通会员";
        boolean hasVip = cardMapper.selectCount(new LambdaQueryWrapper<GdMemberCard>()
                .eq(GdMemberCard::getMemberId, memberId).eq(GdMemberCard::getStatus, 0)
                .gt(GdMemberCard::getExpireTime, LocalDateTime.now())) > 0;
        if (hasVip) { limit = Math.max(limit, vipQ); tier = "会员卡用户"; }
        boolean isRef = workerMapper.selectCount(new LambdaQueryWrapper<GdEventWorker>()
                .eq(GdEventWorker::getMemberId, memberId)) > 0;
        if (isRef) { limit = Math.max(limit, refQ); tier = "认证裁判/工作人员"; }

        LocalDateTime start = LocalDate.now().atStartOfDay();
        long used = msgMapper.selectCount(new LambdaQueryWrapper<GdAiMessage>()
                .eq(GdAiMessage::getMemberId, memberId).eq(GdAiMessage::getRole, "user")
                .ge(GdAiMessage::getCreateTime, start));
        String provider = configService.get("gd.ai.provider", "local_rag");
        boolean llmReady = "openai_compat".equalsIgnoreCase(provider) && !configService.get("gd.ai.apiKey", "").isBlank();
        return Map.of(
                "tier", tier, "limit", limit, "used", used, "remain", Math.max(0, limit - used),
                "mode", llmReady ? "online_llm" : "local_rag",
                "model", llmReady ? configService.get("gd.ai.model", "llm") : "山城约掼权威知识库 RAG"
        );
    }

    /** 创建新会话 */
    public GdAiSession createSession(Long memberId, String scene, String rulePack, String title) {
        GdAiSession s = new GdAiSession();
        s.setMemberId(memberId);
        s.setScene(scene == null || scene.isBlank() ? "general" : scene);
        s.setRulePack(rulePack == null || rulePack.isBlank() ? "ALL" : rulePack);
        s.setTitle(title == null || title.isBlank() ? "新对话" : truncate(title.trim(), 48));
        s.setMsgCount(0);
        s.setLastMsgTime(LocalDateTime.now());
        sessionMapper.insert(s);
        return s;
    }

    /** 发送提问并返回 AI 回答 + 溯源引用 + 追问建议 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> chat(Long memberId, Long sessionId, String question, String scene, String rulePack) {
        long t0 = System.currentTimeMillis();
        if (question == null || question.isBlank()) throw new BizException("请输入您想咨询的掼蛋问题");
        String q = question.trim();
        if (q.length() > 500) throw new BizException("单次提问请控制在 500 字以内");

        Map<String, Object> qInfo = quota(memberId);
        if (((Number) qInfo.get("remain")).longValue() <= 0) {
            throw new BizException("今日 AI 提问次数已达上限（" + qInfo.get("limit") + " 次），明日零点自动重置");
        }

        GdAiSession sess = null;
        if (sessionId != null) {
            sess = sessionMapper.selectById(sessionId);
            if (sess == null || !memberId.equals(sess.getMemberId())) throw new BizException(403, "无权访问该对话");
        }
        String effScene = scene != null && !scene.isBlank() ? scene : (sess != null ? sess.getScene() : "general");
        String effPack = rulePack != null && !rulePack.isBlank() ? rulePack : (sess != null ? sess.getRulePack() : "ALL");
        if (sess == null) {
            sess = createSession(memberId, effScene, effPack, truncate(q, 32));
        } else if ("新对话".equals(sess.getTitle())) {
            sessionMapper.update(null, new LambdaUpdateWrapper<GdAiSession>()
                    .eq(GdAiSession::getId, sess.getId()).set(GdAiSession::getTitle, truncate(q, 32)));
            sess.setTitle(truncate(q, 32));
        }

        String intent = detectIntent(q, effScene);
        GdAiMessage userMsg = new GdAiMessage();
        userMsg.setSessionId(sess.getId()); userMsg.setMemberId(memberId);
        userMsg.setRole("user"); userMsg.setContent(q); userMsg.setIntent(intent);
        userMsg.setModelName("user"); userMsg.setLatencyMs(0); userMsg.setFeedback(0);
        msgMapper.insert(userMsg);

        // 1. 涉赌 / 作弊红线拒答护栏
        String hitRed = checkRedLine(q);
        String answer;
        String modelUsed = "local-rag";
        List<Map<String, Object>> citations = new ArrayList<>();
        if (hitRed != null) {
            modelUsed = "compliance-guard";
            answer = "【绿色竞技合规提示】抱歉，您的问题涉及敏感词「" + hitRed + "」。\n\n"
                    + "**山城约掼**（重庆市沙坪坝区掼牌运动协会旗下平台）严格倡导健康、绿色、文明的智力竞技运动，**严禁任何形式的现金彩头、赌博下注、筹码交易或作弊外挂行为**。\n\n"
                    + "如需咨询正规竞赛规则、国际版 39 条判罚、牌理技巧、淮安国标算分或等级认定，欢迎随时向我提问！";
        } else {
            // 2. Hybrid 知识库检索 Top-5 切片
            List<GdKbChunk> chunks = kbService.searchChunks(q, effPack, 5);
            for (GdKbChunk c : chunks) {
                Map<String, Object> cit = new LinkedHashMap<>();
                cit.put("chunkId", c.getId());
                cit.put("docId", c.getDocId());
                cit.put("docTitle", c.getDocTitle() == null ? "权威知识文档" : c.getDocTitle());
                cit.put("docCode", c.getDocCode() == null ? "" : c.getDocCode());
                cit.put("chapter", c.getChapter() == null ? "" : c.getChapter());
                cit.put("clauseNo", c.getClauseNo() == null ? "" : c.getClauseNo());
                cit.put("rulePack", c.getRulePack() == null ? "COMMON" : c.getRulePack());
                cit.put("snippet", truncate(c.getContent().replace("\n", " "), 120));
                citations.add(cit);
            }

            // 3. 若配置了在线大模型 API Key，优先走 WorkBuddy / OpenAI 兼容网关（支持主备模型切换 + 失败自动降级本地 RAG）
            String provider = configService.get("gd.ai.provider", "local_rag");
            String apiKey = configService.get("gd.ai.apiKey", "").trim();
            LlmResult llm = null;
            if (onlineEnabled && "openai_compat".equalsIgnoreCase(provider) && !apiKey.isEmpty()) {
                int maxTokens = (int) Math.max(64, Math.min(8192, configService.getLong("gd.ai.maxTokens", 768)));
                llm = callOpenAiCompatWithFallback("scyg-s-" + sess.getId(), sess.getId(), q, effScene, effPack, chunks, apiKey, maxTokens);
                if (llm != null && llm.content() != null && !llm.content().isBlank()) {
                    modelUsed = llm.modelUsed();
                }
            }
            answer = (llm != null && llm.content() != null && !llm.content().isBlank())
                    ? llm.content()
                    : buildLocalRagAnswer(q, intent, effPack, chunks);
        }

        int latency = (int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - t0);
        String citJson = "[]";
        try { citJson = objectMapper.writeValueAsString(citations); } catch (Exception ignored) {}

        GdAiMessage aiMsg = new GdAiMessage();
        aiMsg.setSessionId(sess.getId()); aiMsg.setMemberId(memberId);
        aiMsg.setRole("assistant"); aiMsg.setContent(answer);
        aiMsg.setCitationsJson(citJson); aiMsg.setIntent(intent);
        aiMsg.setModelName(modelUsed); aiMsg.setLatencyMs(latency); aiMsg.setFeedback(0);
        msgMapper.insert(aiMsg);

        sessionMapper.update(null, new LambdaUpdateWrapper<GdAiSession>()
                .eq(GdAiSession::getId, sess.getId())
                .setSql("msg_count = IFNULL(msg_count,0) + 2")
                .set(GdAiSession::getLastMsgTime, LocalDateTime.now()));

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("session", sess);
        resp.put("userMessage", userMsg);
        resp.put("assistantMessage", aiMsg);
        resp.put("citations", citations);
        resp.put("followUps", suggestFollowUps(intent, q));
        resp.put("quota", quota(memberId));
        return resp;
    }

    /** 公开免登录试用快速查（不落会话，限短问句，方便游客体验 AI 知识助手） */
    public Map<String, Object> guestAsk(String question, String rulePack) {
        if (question == null || question.isBlank()) throw new BizException("请输入您想咨询的问题");
        String q = truncate(question.trim(), 200);
        String hitRed = checkRedLine(q);
        String intent = detectIntent(q, "general");
        if (hitRed != null) {
            return Map.of("answer", "【绿色竞技合规提示】抱歉，问题包含敏感词「" + hitRed + "」，本平台仅提供绿色智力竞技知识问答。",
                    "citations", List.of(), "followUps", suggestFollowUps("general", ""), "modelName", "compliance-guard");
        }
        List<GdKbChunk> chunks = kbService.searchChunks(q, rulePack == null ? "ALL" : rulePack, 4);
        List<Map<String, Object>> citations = new ArrayList<>();
        for (GdKbChunk c : chunks) {
            citations.add(Map.of(
                    "chunkId", c.getId(), "docId", c.getDocId(),
                    "docTitle", c.getDocTitle() == null ? "权威知识文档" : c.getDocTitle(),
                    "clauseNo", c.getClauseNo() == null ? "" : c.getClauseNo(),
                    "rulePack", c.getRulePack() == null ? "COMMON" : c.getRulePack(),
                    "snippet", truncate(c.getContent().replace("\n", " "), 110)
            ));
        }
        String effPack = rulePack == null ? "ALL" : rulePack;
        String answer = null;
        String modelName = "local-rag";
        String provider = configService.get("gd.ai.provider", "local_rag");
        String apiKey = configService.get("gd.ai.apiKey", "").trim();
        if (onlineEnabled && "openai_compat".equalsIgnoreCase(provider) && !apiKey.isEmpty()) {
            String gSess = "scyg-guest-" + UUID.randomUUID().toString().substring(0, 12);
            LlmResult llm = callOpenAiCompatWithFallback(gSess, null, q, "guest", effPack, chunks, apiKey, 360);
            if (llm != null && llm.content() != null && !llm.content().isBlank()) {
                answer = llm.content();
                modelName = llm.modelUsed();
            }
        }
        if (answer == null) {
            answer = buildLocalRagAnswer(q, intent, effPack, chunks);
        }
        return Map.of(
                "answer", answer,
                "citations", citations,
                "followUps", suggestFollowUps(intent, q),
                "modelName", modelName
        );
    }

    /** 评价 AI 回答（👍=1 / 👎=-1 / 取消=0） */
    public void feedback(Long memberId, Long msgId, int feedback, String note) {
        GdAiMessage m = msgMapper.selectById(msgId);
        if (m == null || !memberId.equals(m.getMemberId())) throw new BizException(403, "无权评价该消息");
        int fb = feedback > 0 ? 1 : (feedback < 0 ? -1 : 0);
        msgMapper.update(null, new LambdaUpdateWrapper<GdAiMessage>()
                .eq(GdAiMessage::getId, msgId)
                .set(GdAiMessage::getFeedback, fb)
                .set(GdAiMessage::getFeedbackNote, note == null ? "" : truncate(note.trim(), 180)));
    }

    /** 管理员将高价值/低分 AI 问答一键转为知识库 FAQ 文档并自动切片索引 */
    @Transactional(rollbackFor = Exception.class)
    public GdKbDoc convertToFaq(Long aiMsgId, String title, String customAnswer) {
        GdAiMessage ai = msgMapper.selectById(aiMsgId);
        if (ai == null) throw new BizException("消息记录不存在");
        GdAiMessage prevUser = msgMapper.selectOne(new LambdaQueryWrapper<GdAiMessage>()
                .eq(GdAiMessage::getSessionId, ai.getSessionId())
                .eq(GdAiMessage::getRole, "user")
                .lt(GdAiMessage::getId, ai.getId())
                .orderByDesc(GdAiMessage::getId).last("limit 1"));
        String qText = prevUser != null ? prevUser.getContent() : "常见问答";
        String finalTitle = title != null && !title.isBlank() ? title.trim() : ("FAQ：" + truncate(qText, 50));
        String finalAns = customAnswer != null && !customAnswer.isBlank() ? customAnswer.trim() : ai.getContent();

        GdKbDoc doc = new GdKbDoc();
        doc.setCategoryId(8L); // 常见FAQ
        doc.setTitle(finalTitle);
        doc.setDocCode("SCYG-FAQ-AI-" + aiMsgId);
        doc.setAuthorOrg("山城约掼AI知识运营");
        doc.setRulePack("COMMON");
        doc.setVersion("V3.0");
        doc.setSummary(truncate(qText, 120));
        doc.setTags("FAQ,AI沉淀");
        doc.setContentMd("# " + finalTitle + "\n\n## 问题\n" + qText + "\n\n## 标准解答\n" + finalAns);
        doc.setPublishStatus(1);
        doc.setIsFeatured(0);
        doc.setIsBanner(0);
        doc.setViewCount(0); doc.setLikeCount(0); doc.setShareCount(0); doc.setSort(50);
        docMapper.insert(doc);
        kbService.reindexDoc(doc.getId());

        msgMapper.update(null, new LambdaUpdateWrapper<GdAiMessage>()
                .eq(GdAiMessage::getId, aiMsgId).set(GdAiMessage::getConvertedFaqId, doc.getId()));
        return doc;
    }

    /** 本地结构化权威 RAG 问答组装（含 4 处跨文档冲突双口径 + 平台简介 + 条文精编） */
    private String buildLocalRagAnswer(String q, String intent, String rulePack, List<GdKbChunk> chunks) {
        StringBuilder sb = new StringBuilder();
        String uq = q.toUpperCase();

        // 确定性专题精答头（命中 4 处跨文档冲突 / 平台简介 / 核心公式）
        if (q.contains("山城约掼") && (q.contains("简介") || q.contains("介绍") || q.contains("什么") || q.contains("定位") || q.contains("业务") || q.contains("协会"))) {
            sb.append("### 山城约掼俱乐部官方简介\n")
              .append("**运营主体**：重庆市沙坪坝区掼牌运动协会 · 山城约掼俱乐部\n")
              .append("**核心定位**：「以牌会友、竞技修身、链接圈层、赋能社交」，深耕 **体育化、竞技化、教育化、文化化、圈层化** 五大方向。\n")
              .append("**四大核心业务**：\n")
              .append("1. 标准化赛事运营（开业邀请赛/季度积分赛/年度排位赛/高校校友联赛/商会联谊赛，统一瑞士轮积分与专业执裁）\n")
              .append("2. 选手等级认证与培训（业余 1-9 级、专业 1-9 段评定与教学/裁判培训）\n")
              .append("3. 圈层社交资源链接（重庆高校校友、商会企业家与行业精英高端社交）\n")
              .append("4. 品牌文化传播（标准化视觉、荣誉墙、直播与赛事纪实）\n\n");
        } else if (q.contains("迟到")) {
            sb.append("### ⚖️ 跨文档双口径提示：迟到判罚\n")
              .append("关于 **迟到 5~10 分钟**，两套权威规则存在 **1 级差异**，请以当场《竞赛规程》为准：\n")
              .append("- **国标试行（CN_STD）**：迟到 5~10 分钟，非违规方 **升 2 级（从 4 打起）**。\n")
              .append("- **国际版 39 条（INTL_2026 · 第十一条）**：迟到 5~10 分钟，非违规方 **升 3 级（从 5 打起）**；超 10 分钟判弃权（常见 `6:2` 计对手胜）。\n\n");
        } else if (q.contains("轮空")) {
            sb.append("### ⚖️ 跨文档双口径提示：轮空计分\n")
              .append("- **国标试行（CN_STD）**：瑞士制轮空常记 **1.5 场分 + 固定级差分（如 17）**。\n")
              .append("- **轮次大分制**：轮空常记 **2 场分**（山城约掼编排台支持 `2.0 / 1.5 / 1.0` 场分及是否计胜轮自由配置）。\n\n");
        } else if (q.contains("贡错") || (q.contains("进贡") && q.contains("错"))) {
            sb.append("### ⚖️ 贡错牌判罚速查\n")
              .append("- **未跟牌 / 未开打前发现**：退回重贡正确最大牌，并给予警告/记违规 1 次。\n")
              .append("- **对手已跟牌 / 已正常开打**：按严重程序违规处理，通常判违规方 **双下 / 判负**。\n")
              .append("- *提示*：两张 **红心逢人配（当前级牌）不可作为最大牌进贡**。\n\n");
        } else if (q.contains("同花顺") && (q.contains("炸") || q.contains("大"))) {
            sb.append("### 🃏 炸弹大小阶梯结论\n")
              .append("**同花顺（5张同花连续单牌）大于 5 张普通炸弹，小于 6 张普通炸弹！**\n")
              .append("完整顺序：`天王炸(四王) > 10炸 > 9炸 > 8炸 > 7炸 > 6炸 > 同花顺 > 5炸 > 4炸`。\n\n");
        } else if (q.contains("淮安") || (uq.contains("过A") && q.contains("分"))) {
            sb.append("### 🧮 淮安国标精细积分公式\n")
              .append("`总分 = 基础分（打过A=102 / 领先=100 / 平=50 / 负=0） + 牌级分（2~14） + 级差分（A-B）`\n")
              .append("例如：打过 A（15）胜对手打 8（8），A 方得分 = `102 + 14 + (15-8) = 123` 分。\n")
              .append("*可在知识库首页直接使用「4 套积分试算器」一键验算。*\n\n");
        } else if (q.contains("江湖名号") || q.contains("等级") && (uq.contains("GB") || q.contains("几级") || q.contains("团体") || q.contains("公示"))) {
            sb.append("### 🏅 等级认定核心要点（GB-GP-2026-003）\n")
              .append("- **个人技术等级（9 级）**：业余 `L1–L5` + 高手 `M1–M4`（另山城约掼俱乐部同时衔接协会业余 1-9 级 / 专业 1-9 段评定）。\n")
              .append("- **团体等级（6 级）**：`T1–T6`。\n")
              .append("- **阳光公示**：审核通过后须经 **5 个工作日公示**，有异议暂停发证。\n")
              .append("- **江湖名号边界**：仅限海报、社群与个人主页展示，**严禁印入正式认证证书**！\n\n");
        } else if (q.contains("累计") && (q.contains("违规") || q.contains("判负"))) {
            sb.append("### ⚖️ 累计违规与申诉时限\n")
              .append("- 按《国际版统一判罚细则》，**单局内累计 2 次任意违规直接判负**。\n")
              .append("- 按《全球权威掼蛋比赛规则》，成绩更正与申诉常规时限为 **当轮成绩公示后 30 分钟内**。\n\n");
        }

        if (!chunks.isEmpty()) {
            sb.append(sb.length() > 0 ? "### 📚 命中权威条文依据\n" : "根据 **山城约掼权威知识库** 为您检索到以下核心依据：\n\n");
            int show = Math.min(3, chunks.size());
            for (int i = 0; i < show; i++) {
                GdKbChunk c = chunks.get(i);
                String packTag = "CN_STD".equals(c.getRulePack()) ? "国标试行" : "INTL_2026".equals(c.getRulePack()) ? "国际版" : "通用";
                sb.append(i + 1).append(". **《").append(c.getDocTitle() == null ? "权威文档" : c.getDocTitle()).append("》**")
                  .append("〔").append(packTag);
                if (c.getClauseNo() != null && !c.getClauseNo().isBlank()) sb.append(" · ").append(c.getClauseNo());
                sb.append("〕\n")
                  .append(truncate(c.getContent().replaceAll("\\n{2,}", "\n"), 300))
                  .append("\n\n");
            }
            sb.append("点击下方 **「参考依据」** 可直达对应权威文档阅读完整原文。");
        } else if (sb.length() == 0) {
            sb.append("暂未在权威知识库中检索到与「").append(q).append("」高度匹配的条文。\n\n")
              .append("您可以尝试换用更具体的关键词，例如：`逢人配`、`抗贡`、`迟到判罚`、`贡错牌`、`3W 炸弹原则`、`3T 教学法`、`淮安国标积分`、`GB-GP-2026-003`、`山城约掼简介` 等。");
        }
        sb.append("\n\n> AI 助手基于山城约掼权威知识库生成，正式赛场争议请以当值裁判长裁决为准。");
        return sb.toString();
    }

    /**
     * 主备模型自动切换调用 WorkBuddy / OpenAI 兼容协议网关（遵循《08-客户API-Key接入指南》）：
     * - 透传 X-Session-ID（多轮粘性路由提升缓存命中）与 Idempotency-Key（每轮独立 UUID）
     * - 严格校验 1..64 条非空消息且总 UTF-8 字节 ≤ 58,000（预留安全裕度）
     * - 遇到 503 NO_UPSTREAM_AVAILABLE / 429 / 超时时自动尝试备用模型，仍失败则返回 null 降级本地 RAG
     */
    private LlmResult callOpenAiCompatWithFallback(String xSessionId, Long dbSessionId, String question,
                                                   String scene, String rulePack, List<GdKbChunk> chunks,
                                                   String apiKey, int maxTokens) {
        String primary = configService.get("gd.ai.model", "glm-5.3-flash").trim();
        String fallback = configService.get("gd.ai.fallbackModel", "hy4-flash").trim();
        List<String> candidates = new ArrayList<>();
        if (!primary.isEmpty()) candidates.add(primary);
        if (!fallback.isEmpty() && !fallback.equals(primary)) candidates.add(fallback);

        for (String model : candidates) {
            LlmResult r = callSingleModel(xSessionId, dbSessionId, model, question, scene, rulePack, chunks, apiKey, maxTokens);
            if (r != null) return r;
        }
        return null;
    }

    private LlmResult callSingleModel(String xSessionId, Long dbSessionId, String model, String question,
                                      String scene, String rulePack, List<GdKbChunk> chunks,
                                      String apiKey, int maxTokens) {
        try {
            String baseUrl = configService.get("gd.ai.baseUrl", "https://lys139.lianyishun.com/workbuddy/v1").replaceAll("/+$", "");
            String sysPrompt = configService.get("gd.ai.systemPrompt", "你是山城约掼官方权威掼蛋AI知识助手。");

            StringBuilder ctx = new StringBuilder();
            ctx.append(sysPrompt)
               .append("\n当前场景：").append(scene).append("，优先口径：").append(rulePack)
               .append("\n重要约束：请严格基于下方【参考知识库条文】用简洁准确的中文作答；若条文涉及国标试行(CN_STD)与国际版(INTL_2026)差异须并行标注；严禁编造条文。\n\n【参考知识库条文】\n");
            for (int i = 0; i < chunks.size(); i++) {
                GdKbChunk c = chunks.get(i);
                ctx.append("[").append(i + 1).append("] 《").append(c.getDocTitle()).append("》(")
                   .append(c.getRulePack()).append(" · ").append(c.getClauseNo()).append(")\n")
                   .append(truncate(c.getContent(), 500)).append("\n\n");
            }
            if (question.contains("迟到")) {
                ctx.append("【强制双口径校核】迟到 5~10 分钟：国标试行(CN_STD)非违规方升 2 级；国际版(INTL_2026 第十一条)非违规方升 3 级；超 10 分钟判弃权。\n");
            } else if (question.contains("轮空")) {
                ctx.append("【强制双口径校核】轮空：国标试行常记 1.5 场分 + 固定级差分；轮次大分制常记 2 场分。\n");
            }

            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", trimUtf8(ctx.toString(), 28000)));
            if (dbSessionId != null) {
                List<GdAiMessage> hist = msgMapper.selectList(new LambdaQueryWrapper<GdAiMessage>()
                        .eq(GdAiMessage::getSessionId, dbSessionId).orderByDesc(GdAiMessage::getId).last("limit 5"));
                Collections.reverse(hist);
                for (int i = 0; i < hist.size() - 1; i++) {
                    GdAiMessage hm = hist.get(i);
                    String hc = hm.getContent() == null ? "" : truncate(hm.getContent().trim(), 400);
                    if (!hc.isEmpty()) {
                        messages.add(Map.of("role", "user".equals(hm.getRole()) ? "user" : "assistant", "content", hc));
                    }
                }
            }
            messages.add(Map.of("role", "user", "content", trimUtf8(question.trim(), 4000)));

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", model);
            payload.put("max_tokens", Math.max(1, Math.min(8192, maxTokens)));
            payload.put("stream", false);
            payload.put("temperature", 0.25);
            payload.put("messages", messages);

            byte[] bodyBytes = objectMapper.writeValueAsBytes(payload);
            String safeSess = (xSessionId == null ? "scyg-default" : xSessionId.replaceAll("\\s+", "")).substring(0, Math.min(64, (xSessionId == null ? 12 : xSessionId.replaceAll("\\s+", "").length())));
            String idemKey = UUID.randomUUID().toString();

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(45))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("X-Session-ID", safeSess)
                    .header("Idempotency-Key", idemKey)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(bodyBytes))
                    .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String reqId = resp.headers().firstValue("X-Request-ID").orElse("-");
            if (resp.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(resp.body());
                String txt = root.path("choices").path(0).path("message").path("content").asText("");
                JsonNode usage = root.path("usage");
                log.info("AI gateway OK model={} reqId={} promptTokens={} cachedTokens={} completionTokens={}",
                        model, reqId,
                        usage.path("prompt_tokens").asInt(-1),
                        usage.path("prompt_tokens_details").path("cached_tokens").asInt(0),
                        usage.path("completion_tokens").asInt(-1));
                if (!txt.isBlank()) return new LlmResult(txt.trim(), model, reqId);
            } else {
                String errCode = "";
                try { errCode = objectMapper.readTree(resp.body()).path("error").path("code").asText(""); } catch (Exception ignored) {}
                log.warn("AI gateway failed model={} status={} code={} reqId={}, trying next/fallback",
                        model, resp.statusCode(), errCode, reqId);
            }
        } catch (Exception ex) {
            log.warn("AI gateway error model={} msg={}, trying next/fallback", model, ex.getMessage());
        }
        return null;
    }

    /** 管理员后台测试 AI 网关连通性（先拉 /models，再发轻量探测，绝不回显 API Key） */
    public Map<String, Object> testGateway(String baseUrlIn, String modelIn, String apiKeyIn, boolean probeChat) {
        long t0 = System.currentTimeMillis();
        String baseUrl = (baseUrlIn != null && !baseUrlIn.isBlank()
                ? baseUrlIn : configService.get("gd.ai.baseUrl", "https://lys139.lianyishun.com/workbuddy/v1"))
                .trim().replaceAll("/+$", "");
        String apiKey = (apiKeyIn != null && !apiKeyIn.isBlank() && !apiKeyIn.contains("****"))
                ? apiKeyIn.trim() : configService.get("gd.ai.apiKey", "").trim();
        String model = (modelIn != null && !modelIn.isBlank()
                ? modelIn : configService.get("gd.ai.model", "glm-5.3-flash")).trim();
        if (apiKey.isEmpty()) throw new BizException("请先配置或输入有效的 API Key");

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("baseUrl", baseUrl);
        res.put("model", model);
        List<String> models = new ArrayList<>();
        try {
            HttpRequest mReq = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/models"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + apiKey)
                    .GET().build();
            HttpResponse<String> mResp = HTTP.send(mReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            res.put("modelsHttpStatus", mResp.statusCode());
            if (mResp.statusCode() == 200) {
                JsonNode arr = objectMapper.readTree(mResp.body()).path("data");
                if (arr.isArray()) {
                    for (JsonNode n : arr) {
                        String id = n.path("id").asText("");
                        if (!id.isEmpty()) models.add(id);
                    }
                }
            } else {
                res.put("ok", false);
                res.put("message", "拉取模型列表失败（HTTP " + mResp.statusCode() + "），请核对 Base URL 与 API Key");
                res.put("latencyMs", System.currentTimeMillis() - t0);
                return res;
            }
            res.put("models", models);

            if (!probeChat) {
                res.put("ok", true);
                res.put("message", "鉴权成功，可用模型：" + String.join("、", models));
                res.put("latencyMs", System.currentTimeMillis() - t0);
                return res;
            }

            Map<String, Object> payload = Map.of(
                    "model", model,
                    "messages", List.of(Map.of("role", "user", "content", "回复“山城约掼AI连通正常”即可。")),
                    "max_tokens", 32,
                    "stream", false
            );
            HttpRequest cReq = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(35))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("X-Session-ID", "scyg-admin-probe")
                    .header("Idempotency-Key", UUID.randomUUID().toString())
                    .POST(HttpRequest.BodyPublishers.ofByteArray(objectMapper.writeValueAsBytes(payload)))
                    .build();
            HttpResponse<String> cResp = HTTP.send(cReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String reqId = cResp.headers().firstValue("X-Request-ID").orElse("");
            res.put("chatHttpStatus", cResp.statusCode());
            res.put("requestId", reqId);
            if (cResp.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(cResp.body());
                res.put("ok", true);
                res.put("replyPreview", truncate(root.path("choices").path(0).path("message").path("content").asText("").trim(), 120));
                res.put("usage", objectMapper.convertValue(root.path("usage"), Map.class));
                res.put("message", "模型 " + model + " 对话探测成功");
            } else {
                JsonNode err = objectMapper.readTree(cResp.body()).path("error");
                res.put("ok", false);
                res.put("errorCode", err.path("code").asText("HTTP_" + cResp.statusCode()));
                res.put("message", err.path("message").asText("上游返回 HTTP " + cResp.statusCode()));
            }
        } catch (Exception ex) {
            res.put("ok", false);
            res.put("message", "连接异常：" + ex.getMessage());
        }
        res.put("latencyMs", System.currentTimeMillis() - t0);
        return res;
    }

    private static String trimUtf8(String s, int maxBytes) {
        if (s == null) return "";
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        if (b.length <= maxBytes) return s;
        int end = s.length();
        while (end > 0 && s.substring(0, end).getBytes(StandardCharsets.UTF_8).length > maxBytes) {
            end = Math.max(0, end - 32);
        }
        return s.substring(0, end);
    }

    private String checkRedLine(String q) {
        for (String w : RED_LINE) {
            if (q.contains(w)) return w;
        }
        try {
            complianceService.check(q);
            return null;
        } catch (BizException ex) {
            return "违规敏感词";
        }
    }

    private String detectIntent(String q, String scene) {
        if (q.contains("迟到") || q.contains("判罚") || q.contains("弃权") || q.contains("贡错") || q.contains("越序") || q.contains("报牌") || q.contains("违规") || "referee".equals(scene)) return "penalty";
        if (q.contains("积分") || q.contains("算分") || q.contains("淮安") || q.contains("级差") || q.contains("轮空")) return "scoring";
        if (q.contains("等级") || q.contains("段位") || q.contains("名号") || q.contains("公示") || q.contains("认证") || "rank".equals(scene)) return "rank";
        if (q.contains("技巧") || q.contains("口诀") || q.contains("3W") || q.contains("3w") || q.contains("3T") || q.contains("导师") || q.contains("三十六计") || "coach".equals(scene)) return "coach";
        if (q.contains("山城约掼") || q.contains("简介") || q.contains("报名") || q.contains("退费") || q.contains("大屏") || q.contains("掼豆") || "guide".equals(scene)) return "guide";
        return "rule";
    }

    private List<String> suggestFollowUps(String intent, String q) {
        return switch (intent) {
            case "penalty" -> List.of("贡错牌对手已跟牌怎么判？", "单局累计违规几次直接判负？", "成绩申诉时限是多久？");
            case "scoring" -> List.of("淮安国标精细积分怎么算？", "瑞士制轮空记多少场分？", "单局双上和单下各升几级？");
            case "rank" -> List.of("江湖名号能印在正式证书上吗？", "等级认定公示需要几天？", "国际准导师分哪几个等级？");
            case "coach" -> List.of("什么是唐氏 3W 炸弹原则？", "掼蛋八大经典口诀有哪些？", "3T 教学法指什么？");
            default -> List.of("介绍一下山城约掼俱乐部？", "同花顺和 5 炸、6 炸哪个大？", "双下什么条件可以抗贡？");
        };
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
