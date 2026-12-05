package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** H5 权威掼蛋知识库、知识宣传、平台简介与科普每日一题接口 */
@RestController
@RequestMapping("/api/app/kb")
@RequiredArgsConstructor
public class AppKbController {
    private final KbService kbService;
    private final GdKbCategoryService categoryService;
    private final GdKbDocService docService;
    private final GdKbChunkService chunkService;
    private final GdKbQuizService quizService;
    private final GdKbQuizLogService quizLogService;
    private final ConfigService configService;

    /** 官方平台简介（「山城约掼俱乐部简介」） */
    @Anonymous
    @GetMapping("/about")
    public R<Map<String, Object>> about() {
        return R.ok(kbService.about());
    }

    /** 知识库与知识宣传首页 */
    @Anonymous
    @GetMapping("/home")
    public R<Map<String, Object>> home() {
        return R.ok(kbService.home());
    }

    /** 按分类/口径/关键词筛选文档 */
    @Anonymous
    @GetMapping("/docs")
    public R<List<GdKbDoc>> docs(@RequestParam(required = false) Long categoryId,
                                 @RequestParam(required = false) String rulePack,
                                 @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<GdKbDoc> qw = new LambdaQueryWrapper<GdKbDoc>()
                .eq(GdKbDoc::getPublishStatus, 1)
                .eq(categoryId != null && categoryId > 0, GdKbDoc::getCategoryId, categoryId)
                .eq(rulePack != null && !rulePack.isBlank() && !"ALL".equalsIgnoreCase(rulePack), GdKbDoc::getRulePack, rulePack)
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(GdKbDoc::getTitle, keyword).or().like(GdKbDoc::getTags, keyword)
                        .or().like(GdKbDoc::getSummary, keyword).or().like(GdKbDoc::getDocCode, keyword))
                .select(GdKbDoc::getId, GdKbDoc::getCategoryId, GdKbDoc::getTitle, GdKbDoc::getDocCode,
                        GdKbDoc::getAuthorOrg, GdKbDoc::getRulePack, GdKbDoc::getVersion, GdKbDoc::getSummary,
                        GdKbDoc::getCover, GdKbDoc::getTags, GdKbDoc::getViewCount, GdKbDoc::getLikeCount,
                        GdKbDoc::getShareCount, GdKbDoc::getIsFeatured, GdKbDoc::getIsBanner, GdKbDoc::getChunkCount, GdKbDoc::getSort)
                .orderByAsc(GdKbDoc::getSort, GdKbDoc::getId);
        List<GdKbDoc> list = docService.list(qw);
        Map<Long, String> cm = categoryService.list().stream()
                .collect(Collectors.toMap(GdKbCategory::getId, GdKbCategory::getName, (a, b) -> a));
        list.forEach(d -> d.setCategoryName(cm.getOrDefault(d.getCategoryId(), "")));
        return R.ok(list);
    }

    /** 文档详情 + 章节切片列表（浏览量 +1） */
    @Anonymous
    @GetMapping("/docs/{id}")
    public R<Map<String, Object>> docDetail(@PathVariable Long id) {
        GdKbDoc doc = docService.getById(id);
        if (doc == null || !Integer.valueOf(1).equals(doc.getPublishStatus())) throw new BizException("文档不存在或未发布");
        kbService.incCounter(id, "view");
        doc.setViewCount((doc.getViewCount() == null ? 0 : doc.getViewCount()) + 1);
        GdKbCategory cat = categoryService.getById(doc.getCategoryId());
        if (cat != null) doc.setCategoryName(cat.getName());
        List<GdKbChunk> chunks = chunkService.list(new LambdaQueryWrapper<GdKbChunk>()
                .eq(GdKbChunk::getDocId, id).eq(GdKbChunk::getStatus, 0)
                .orderByAsc(GdKbChunk::getSort, GdKbChunk::getId));
        return R.ok(Map.of("doc", doc, "chunks", chunks));
    }

    @Anonymous
    @PostMapping("/docs/{id}/like")
    public R<Void> likeDoc(@PathVariable Long id) {
        kbService.incCounter(id, "like");
        return R.okMsg("已点赞");
    }

    @Anonymous
    @PostMapping("/docs/{id}/share")
    public R<Void> shareDoc(@PathVariable Long id) {
        kbService.incCounter(id, "share");
        return R.okMsg("已记录海报分享");
    }

    /** 全文条款检索（MySQL 8 ngram + 领域词加权） */
    @Anonymous
    @GetMapping("/search")
    public R<List<GdKbChunk>> search(@RequestParam String q,
                                     @RequestParam(defaultValue = "ALL") String rulePack,
                                     @RequestParam(defaultValue = "12") int limit) {
        return R.ok(kbService.searchChunks(q, rulePack, limit));
    }

    /** 4 套主流掼蛋积分试算器 */
    @Anonymous
    @GetMapping("/calc-score")
    public R<Map<String, Object>> calcScore(@RequestParam(defaultValue = "A+") String levelA,
                                            @RequestParam(defaultValue = "8") String levelB,
                                            @RequestParam(defaultValue = "12") String combo) {
        return R.ok(kbService.calcScore(levelA, levelB, combo));
    }

    /** 每日一题 / 科普题库列表（隐藏未答题目标准答案） */
    @Anonymous
    @GetMapping("/quizzes")
    public R<Map<String, Object>> quizzes(@RequestParam(required = false) Integer difficulty) {
        List<GdKbQuiz> all = quizService.list(new LambdaQueryWrapper<GdKbQuiz>()
                .eq(GdKbQuiz::getStatus, 0)
                .eq(difficulty != null && difficulty > 0, GdKbQuiz::getDifficulty, difficulty)
                .orderByAsc(GdKbQuiz::getDifficulty, GdKbQuiz::getId));
        LoginUser lu = SecurityUtils.get();
        Map<Long, GdKbQuizLog> todayLogs = new HashMap<>();
        long rewardedToday = 0;
        if (lu != null && LoginUser.TYPE_APP.equals(lu.getUserType())) {
            List<GdKbQuizLog> ls = quizLogService.list(new LambdaQueryWrapper<GdKbQuizLog>()
                    .eq(GdKbQuizLog::getMemberId, lu.getUserId())
                    .eq(GdKbQuizLog::getAnswerDate, LocalDate.now()));
            for (GdKbQuizLog l : ls) {
                todayLogs.put(l.getQuizId(), l);
                if (l.getBeansAwarded() != null && l.getBeansAwarded() > 0) rewardedToday++;
            }
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (GdKbQuiz q : all) {
            GdKbQuizLog done = todayLogs.get(q.getId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", q.getId());
            row.put("categoryId", q.getCategoryId());
            row.put("docId", q.getDocId());
            row.put("clauseNo", q.getClauseNo());
            row.put("question", q.getQuestion());
            row.put("optionA", q.getOptionA());
            row.put("optionB", q.getOptionB());
            row.put("optionC", q.getOptionC());
            row.put("optionD", q.getOptionD());
            row.put("difficulty", q.getDifficulty());
            row.put("beanReward", q.getBeanReward());
            if (done != null) {
                row.put("done", true);
                row.put("chosen", done.getChosen());
                row.put("correct", Integer.valueOf(1).equals(done.getIsCorrect()));
                row.put("answer", q.getAnswer());
                row.put("explanation", q.getExplanation());
                row.put("beansAwarded", done.getBeansAwarded());
            } else {
                row.put("done", false);
            }
            items.add(row);
        }
        return R.ok(Map.of(
                "items", items,
                "rewardedToday", rewardedToday,
                "dailyLimit", configService.getLong("gd.kb.quizDailyLimit", 3L),
                "total", items.size()
        ));
    }

    /** 提交科普答题并领掼豆（需登录） */
    @PostMapping("/quizzes/{id}/submit")
    public R<Map<String, Object>> submitQuiz(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return R.ok(kbService.submitQuiz(SecurityUtils.userId(), id, body == null ? null : body.get("chosen")));
    }
}
