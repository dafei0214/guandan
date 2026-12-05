package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.GdAiMessage;
import com.guandan.biz.entity.GdAiSession;
import com.guandan.biz.service.AiAssistantService;
import com.guandan.biz.service.GdAiMessageService;
import com.guandan.biz.service.GdAiSessionService;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** H5 掼蛋 AI 知识助手（RAG 问答 + 原文溯源 + 会话历史 + 👍👎反馈） */
@RestController
@RequestMapping("/api/app/ai")
@RequiredArgsConstructor
public class AppAiController {
    private final AiAssistantService aiService;
    private final GdAiSessionService sessionService;
    private final GdAiMessageService messageService;

    @Data
    public static class ChatBody {
        private Long sessionId;
        private String question;
        private String scene;
        private String rulePack;
    }

    @Data
    public static class FeedbackBody {
        private Integer feedback;
        private String note;
    }

    @Anonymous
    @GetMapping("/hot-questions")
    public R<List<Map<String, Object>>> hotQuestions() {
        return R.ok(aiService.hotQuestions());
    }

    /** 游客免登录快速问答（走本地权威知识库 RAG，不入库） */
    @Anonymous
    @PostMapping("/guest-ask")
    public R<Map<String, Object>> guestAsk(@RequestBody ChatBody b) {
        return R.ok(aiService.guestAsk(b == null ? null : b.getQuestion(), b == null ? "ALL" : b.getRulePack()));
    }

    @GetMapping("/quota")
    public R<Map<String, Object>> quota() {
        return R.ok(aiService.quota(SecurityUtils.userId()));
    }

    @GetMapping("/sessions")
    public R<List<GdAiSession>> sessions() {
        return R.ok(sessionService.list(new LambdaQueryWrapper<GdAiSession>()
                .eq(GdAiSession::getMemberId, SecurityUtils.userId())
                .orderByDesc(GdAiSession::getLastMsgTime, GdAiSession::getId)
                .last("limit 30")));
    }

    @PostMapping("/sessions")
    public R<GdAiSession> createSession(@RequestBody(required = false) Map<String, String> b) {
        String scene = b == null ? "general" : b.get("scene");
        String pack = b == null ? "ALL" : b.get("rulePack");
        String title = b == null ? "新对话" : b.get("title");
        return R.ok(aiService.createSession(SecurityUtils.userId(), scene, pack, title));
    }

    @DeleteMapping("/sessions/{id}")
    public R<Void> delSession(@PathVariable Long id) {
        GdAiSession s = sessionService.getById(id);
        if (s == null || !SecurityUtils.userId().equals(s.getMemberId())) throw new BizException(403, "无权删除该对话");
        messageService.remove(new LambdaQueryWrapper<GdAiMessage>().eq(GdAiMessage::getSessionId, id));
        sessionService.removeById(id);
        return R.okMsg("已删除对话");
    }

    @GetMapping("/sessions/{id}/messages")
    public R<List<GdAiMessage>> messages(@PathVariable Long id) {
        GdAiSession s = sessionService.getById(id);
        if (s == null || !SecurityUtils.userId().equals(s.getMemberId())) throw new BizException(403, "无权查看该对话");
        return R.ok(messageService.list(new LambdaQueryWrapper<GdAiMessage>()
                .eq(GdAiMessage::getSessionId, id).orderByAsc(GdAiMessage::getId)));
    }

    @PostMapping("/chat")
    public R<Map<String, Object>> chat(@RequestBody ChatBody b) {
        if (b == null) throw new BizException("请输入您的问题");
        return R.ok(aiService.chat(SecurityUtils.userId(), b.getSessionId(), b.getQuestion(), b.getScene(), b.getRulePack()));
    }

    @PostMapping("/messages/{id}/feedback")
    public R<Void> feedback(@PathVariable Long id, @RequestBody FeedbackBody b) {
        aiService.feedback(SecurityUtils.userId(), id, b == null || b.getFeedback() == null ? 0 : b.getFeedback(), b == null ? "" : b.getNote());
        return R.okMsg("感谢您的反馈");
    }
}
