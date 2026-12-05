package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.GdAiMessage;
import com.guandan.biz.entity.GdKbDoc;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.system.entity.SysConfig;
import com.guandan.system.mapper.SysConfigMapper;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/** AI 知识助手问答审计、FAQ 沉淀与网关参数配置 */
@RestController
@RequestMapping("/api/admin/gd/aiLog")
@RequiredArgsConstructor
public class AiLogController extends BaseCrudController<GdAiMessageService, GdAiMessage> {
    @Override public String permPrefix() { return "gd:aiLog"; }
    @Override public String moduleName() { return "AI问答审计"; }

    private final NameHelper nameHelper;
    private final AiAssistantService aiService;
    private final GdAiSessionService sessionService;
    private final GdKbDocService docService;
    private final GdKbChunkService chunkService;
    private final ConfigService configService;
    private final SysConfigMapper configMapper;

    @Override
    protected void fill(List<GdAiMessage> list) {
        if (list == null || list.isEmpty()) return;
        nameHelper.members(list, GdAiMessage::getMemberId, GdAiMessage::setMemberName);
    }

    @GetMapping("/stats")
    @Perm("gd:aiLog:list")
    public R<Map<String, Object>> stats() {
        long totalSessions = sessionService.count();
        long totalAsks = service.count(new LambdaQueryWrapper<GdAiMessage>().eq(GdAiMessage::getRole, "user"));
        long todayAsks = service.count(new LambdaQueryWrapper<GdAiMessage>()
                .eq(GdAiMessage::getRole, "user").ge(GdAiMessage::getCreateTime, LocalDate.now().atStartOfDay()));
        long likes = service.count(new LambdaQueryWrapper<GdAiMessage>().eq(GdAiMessage::getFeedback, 1));
        long dislikes = service.count(new LambdaQueryWrapper<GdAiMessage>().eq(GdAiMessage::getFeedback, -1));
        long faqs = service.count(new LambdaQueryWrapper<GdAiMessage>().isNotNull(GdAiMessage::getConvertedFaqId));
        String provider = configService.get("gd.ai.provider", "local_rag");
        boolean keySet = !configService.get("gd.ai.apiKey", "").isBlank();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalSessions", totalSessions);
        m.put("totalAsks", totalAsks);
        m.put("todayAsks", todayAsks);
        m.put("likes", likes);
        m.put("dislikes", dislikes);
        m.put("convertedFaqs", faqs);
        m.put("docCount", docService.count());
        m.put("chunkCount", chunkService.count());
        m.put("provider", provider);
        m.put("model", configService.get("gd.ai.model", "deepseek-chat"));
        m.put("onlineReady", "openai_compat".equalsIgnoreCase(provider) && keySet);
        return R.ok(m);
    }

    /** 读取 AI 网关配置（API Key 脱敏返回） */
    @GetMapping("/config")
    @Perm("gd:aiLog:list")
    public R<Map<String, Object>> getConfig() {
        String rawKey = configService.get("gd.ai.apiKey", "");
        String masked = rawKey.isBlank() ? "" : (rawKey.length() <= 8 ? "****" : rawKey.substring(0, 4) + "****" + rawKey.substring(rawKey.length() - 4));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("provider", configService.get("gd.ai.provider", "local_rag"));
        m.put("baseUrl", configService.get("gd.ai.baseUrl", "https://lys139.lianyishun.com/workbuddy/v1"));
        m.put("model", configService.get("gd.ai.model", "glm-5.3-flash"));
        m.put("fallbackModel", configService.get("gd.ai.fallbackModel", "hy4-flash"));
        m.put("maxTokens", configService.getLong("gd.ai.maxTokens", 768L));
        m.put("apiKeyMasked", masked);
        m.put("hasApiKey", !rawKey.isBlank());
        m.put("dailyQuotaFree", configService.getLong("gd.ai.dailyQuotaFree", 15L));
        m.put("dailyQuotaVip", configService.getLong("gd.ai.dailyQuotaVip", 60L));
        m.put("dailyQuotaRef", configService.getLong("gd.ai.dailyQuotaRef", 120L));
        m.put("systemPrompt", configService.get("gd.ai.systemPrompt", ""));
        return R.ok(m);
    }

    /** 更新 AI 网关配置（仅当 apiKey 非空且非脱敏占位符时覆盖） */
    @PutMapping("/config")
    @Perm("gd:aiLog:config")
    @Log(title = "AI网关·参数配置", type = Log.BizType.UPDATE)
    public R<Void> saveConfig(@RequestBody Map<String, Object> body) {
        if (body == null) return R.ok();
        putCfg("gd.ai.provider", body.get("provider"));
        putCfg("gd.ai.baseUrl", body.get("baseUrl"));
        putCfg("gd.ai.model", body.get("model"));
        putCfg("gd.ai.fallbackModel", body.get("fallbackModel"));
        putCfg("gd.ai.maxTokens", body.get("maxTokens"));
        Object keyObj = body.get("apiKey");
        if (keyObj != null) {
            String k = String.valueOf(keyObj).trim();
            if ("__CLEAR__".equals(k)) putCfg("gd.ai.apiKey", "");
            else if (!k.isEmpty() && !k.contains("****")) putCfg("gd.ai.apiKey", k);
        }
        putCfg("gd.ai.dailyQuotaFree", body.get("dailyQuotaFree"));
        putCfg("gd.ai.dailyQuotaVip", body.get("dailyQuotaVip"));
        putCfg("gd.ai.dailyQuotaRef", body.get("dailyQuotaRef"));
        putCfg("gd.ai.systemPrompt", body.get("systemPrompt"));
        return R.okMsg("AI 助手参数已保存并实时生效");
    }

    /** 在线测试 AI 网关鉴权、模型列表与轻量对话连通性（不落库、不回显 API Key） */
    @PostMapping("/test")
    @Perm("gd:aiLog:config")
    public R<Map<String, Object>> testGateway(@RequestBody(required = false) Map<String, Object> body) {
        String baseUrl = body != null && body.get("baseUrl") != null ? String.valueOf(body.get("baseUrl")) : null;
        String model = body != null && body.get("model") != null ? String.valueOf(body.get("model")) : null;
        String apiKey = body != null && body.get("apiKey") != null ? String.valueOf(body.get("apiKey")) : null;
        boolean probeChat = body == null || !Boolean.FALSE.equals(body.get("probeChat"));
        return R.ok(aiService.testGateway(baseUrl, model, apiKey, probeChat));
    }

    private void putCfg(String key, Object val) {
        if (val == null) return;
        String s = String.valueOf(val);
        int n = configMapper.update(null, new LambdaUpdateWrapper<SysConfig>()
                .eq(SysConfig::getConfigKey, key).set(SysConfig::getConfigValue, s));
        if (n == 0) {
            SysConfig c = new SysConfig();
            c.setConfigName(key); c.setConfigKey(key); c.setConfigValue(s);
            configMapper.insert(c);
        }
        configService.evict(key);
    }

    /** 一键将优质/低分 AI 问答沉淀为知识库 FAQ 文档并自动切片索引 */
    @PostMapping("/{id}/to-faq")
    @Perm("gd:aiLog:edit")
    @Log(title = "AI审计·转存知识库FAQ", type = Log.BizType.INSERT)
    public R<GdKbDoc> toFaq(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String title = body == null ? null : body.get("title");
        String ans = body == null ? null : body.get("answer");
        return R.ok("已转存为知识库 FAQ 并完成全文索引", aiService.convertToFaq(id, title, ans));
    }
}
