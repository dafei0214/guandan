package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * v3.0 权威掼蛋知识库、知识宣传与科普答题核心服务
 */
@Service
@RequiredArgsConstructor
public class KbService {
    private static final Pattern CHAP_RE = Pattern.compile("^(第[一二三四五六七八九十百0-9]+[章编部节][^。\\n]{0,28})");
    private static final Pattern HEAD_RE = Pattern.compile("^(第[一二三四五六七八九十百0-9]+[章编部节条][\\s、：:.]*.*|[一二三四五六七八九十]+、.*|\\d+[.、]\\s*.{2,36}|#{1,3}\\s+.*)$");
    private static final Pattern CLAUSE_RE = Pattern.compile("(第[一二三四五六七八九十百0-9]+条)");
    private static final List<String> DOMAIN_TERMS = List.of(
            "山城约掼", "沙坪坝", "俱乐部", "逢人配", "天王炸", "同花顺", "炸弹", "钢板", "木板", "三连对", "三带二", "顺子", "级牌",
            "进贡", "还贡", "抗贡", "双下", "单下", "头游", "二游", "三游", "末游", "过A",
            "迟到", "弃权", "判负", "犯规", "违例", "取消资格", "警告", "轮空", "黑名单", "禁赛",
            "贡错牌", "报牌", "主动报牌", "越序", "首发", "跟牌", "多牌", "少牌", "藏牌", "传讯", "拖延", "作弊",
            "申诉", "仲裁", "30分钟", "时限", "洗牌", "切牌", "抓牌", "开闭室", "屏风",
            "瑞士制", "级差分", "升级数", "对手分", "累计分", "淮安", "102", "100",
            "等级认定", "L1", "L5", "M1", "M4", "T1", "T6", "公示", "江湖名号", "证书",
            "3W", "3T", "3O", "三十六计", "八大口诀", "导师", "教练", "年审", "掼豆", "裁判", "大屏"
    );

    private final GdKbCategoryMapper categoryMapper;
    private final GdKbDocMapper docMapper;
    private final GdKbChunkMapper chunkMapper;
    private final GdKbQuizMapper quizMapper;
    private final GdKbQuizLogMapper quizLogMapper;
    private final BeanService beanService;
    private final ConfigService configService;

    /** 获取平台简介（「关于山城约掼」官方介绍文档 + 品牌参数） */
    public Map<String, Object> about() {
        long docId = configService.getLong("gd.brand.intro.docId", 13L);
        GdKbDoc doc = docMapper.selectById(docId);
        if (doc == null) {
            doc = docMapper.selectOne(new LambdaQueryWrapper<GdKbDoc>()
                    .eq(GdKbDoc::getDocCode, "SCYG-ABOUT-001").last("limit 1"));
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("name", "山城约掼俱乐部");
        res.put("slogan", configService.get("gd.brand.slogan", "以牌会友 · 竞技修身 · 链接圈层 · 赋能社交"));
        res.put("operator", configService.get("gd.brand.operator", "重庆市沙坪坝区掼牌运动协会 · 山城约掼俱乐部"));
        res.put("directions", List.of("体育化", "竞技化", "教育化", "文化化", "圈层化"));
        res.put("pillars", List.of(
                Map.of("no", "01", "title", "标准化赛事运营", "desc", "开业邀请赛、季度积分赛、年度排位赛、高校校友联赛、商会联谊赛；统一瑞士轮积分、专业裁判执裁、全程数据与荣誉留存，优胜推荐全国公开赛。"),
                Map.of("no", "02", "title", "等级认证与培训", "desc", "依托协会官方认证体系，开展业余 1-9 级、专业 1-9 段评定，配套系统化教学、教练指导、裁判培训与新手集训。"),
                Map.of("no", "03", "title", "圈层社交资源链接", "desc", "汇聚重庆各大高校校友、商会企业家、行业精英与文体爱好者，以正规赛事为载体，打造纯粹正向的高端线下社交场景。"),
                Map.of("no", "04", "title", "品牌文化传播", "desc", "深耕重庆本土掼牌文化，标准化赛事视觉、荣誉与宣传体系，通过短视频、赛事直播、荣誉墙与纪实正向传播竞技文化。")
        ));
        res.put("values", List.of("文明竞技", "公平公正", "正规专业", "聚力共赢"));
        res.put("doc", doc);
        return res;
    }

    /** 知识库与宣传首页聚合数据 */
    public Map<String, Object> home() {
        List<GdKbCategory> cats = categoryMapper.selectList(new LambdaQueryWrapper<GdKbCategory>()
                .eq(GdKbCategory::getStatus, 0).orderByAsc(GdKbCategory::getSort, GdKbCategory::getId));
        List<GdKbDoc> published = docMapper.selectList(new LambdaQueryWrapper<GdKbDoc>()
                .eq(GdKbDoc::getPublishStatus, 1)
                .select(GdKbDoc::getId, GdKbDoc::getCategoryId, GdKbDoc::getTitle, GdKbDoc::getDocCode,
                        GdKbDoc::getAuthorOrg, GdKbDoc::getRulePack, GdKbDoc::getVersion, GdKbDoc::getSummary,
                        GdKbDoc::getCover, GdKbDoc::getTags, GdKbDoc::getViewCount, GdKbDoc::getLikeCount,
                        GdKbDoc::getShareCount, GdKbDoc::getIsFeatured, GdKbDoc::getIsBanner, GdKbDoc::getChunkCount, GdKbDoc::getSort)
                .orderByAsc(GdKbDoc::getSort, GdKbDoc::getId));
        Map<Long, Long> countMap = published.stream().collect(Collectors.groupingBy(GdKbDoc::getCategoryId, Collectors.counting()));
        Map<Long, String> catNameMap = cats.stream().collect(Collectors.toMap(GdKbCategory::getId, GdKbCategory::getName, (a, b) -> a));
        cats.forEach(c -> c.setDocCount(countMap.getOrDefault(c.getId(), 0L)));
        published.forEach(d -> d.setCategoryName(catNameMap.getOrDefault(d.getCategoryId(), "")));

        long chunkTotal = chunkMapper.selectCount(new LambdaQueryWrapper<GdKbChunk>().eq(GdKbChunk::getStatus, 0));
        long quizTotal = quizMapper.selectCount(new LambdaQueryWrapper<GdKbQuiz>().eq(GdKbQuiz::getStatus, 0));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("categories", cats);
        res.put("banners", published.stream().filter(d -> Integer.valueOf(1).equals(d.getIsBanner())).limit(6).toList());
        res.put("featured", published.stream().filter(d -> Integer.valueOf(1).equals(d.getIsFeatured())).limit(8).toList());
        res.put("docs", published);
        res.put("stats", Map.of("docCount", published.size(), "chunkCount", chunkTotal, "quizCount", quizTotal));
        res.put("slogan", configService.get("gd.brand.slogan", "以牌会友 · 竞技修身 · 链接圈层 · 赋能社交"));
        res.put("operator", configService.get("gd.brand.operator", "重庆市沙坪坝区掼牌运动协会 · 山城约掼俱乐部"));
        return res;
    }

    /** 混合检索：MySQL 8 ngram FULLTEXT 为主，关键词 LIKE 补召回 */
    public List<GdKbChunk> searchChunks(String query, String rulePack, int limit) {
        if (query == null || query.isBlank()) return List.of();
        int cap = Math.min(Math.max(1, limit), 20);
        String clean = query.trim().replaceAll("[\\r\\n\\t]+", " ");
        List<GdKbChunk> hits = new ArrayList<>();
        try {
            hits.addAll(chunkMapper.searchFulltext(clean, rulePack, cap));
        } catch (Exception ignored) {
            // 降级到 LIKE
        }
        Set<Long> seen = hits.stream().map(GdKbChunk::getId).collect(Collectors.toSet());
        // 抽取领域热词做加权补充，确保短问句（如 "3W" / "过A" / "迟到" / "山城约掼"）召回精准
        List<String> matchedTerms = DOMAIN_TERMS.stream().filter(t -> clean.toUpperCase().contains(t.toUpperCase())).toList();
        if (hits.size() < cap) {
            LambdaQueryWrapper<GdKbChunk> qw = new LambdaQueryWrapper<GdKbChunk>().eq(GdKbChunk::getStatus, 0);
            if (rulePack != null && !rulePack.isBlank() && !"ALL".equalsIgnoreCase(rulePack)) {
                qw.in(GdKbChunk::getRulePack, List.of(rulePack, "COMMON"));
            }
            if (!matchedTerms.isEmpty()) {
                qw.and(w -> {
                    for (int i = 0; i < Math.min(4, matchedTerms.size()); i++) {
                        String kw = matchedTerms.get(i);
                        if (i > 0) w.or();
                        w.like(GdKbChunk::getTitle, kw).or().like(GdKbChunk::getKeywords, kw).or().like(GdKbChunk::getContent, kw);
                    }
                });
            } else {
                String tok = clean.length() > 16 ? clean.substring(0, 16) : clean;
                qw.and(w -> w.like(GdKbChunk::getTitle, tok).or().like(GdKbChunk::getContent, tok));
            }
            qw.orderByAsc(GdKbChunk::getSort, GdKbChunk::getId).last("limit " + (cap * 2));
            List<GdKbChunk> extra = chunkMapper.selectList(qw);
            if (!extra.isEmpty()) {
                Set<Long> dids = extra.stream().map(GdKbChunk::getDocId).collect(Collectors.toSet());
                Map<Long, GdKbDoc> dm = docMapper.selectBatchIds(dids).stream()
                        .filter(d -> Integer.valueOf(1).equals(d.getPublishStatus()))
                        .collect(Collectors.toMap(GdKbDoc::getId, x -> x));
                for (GdKbChunk c : extra) {
                    GdKbDoc d = dm.get(c.getDocId());
                    if (d == null || !seen.add(c.getId())) continue;
                    c.setDocTitle(d.getTitle());
                    c.setDocCode(d.getDocCode());
                    c.setScore(0.5);
                    hits.add(c);
                    if (hits.size() >= cap) break;
                }
            }
        }
        // 对命中标题/关键词的领域词做轻量二次重排
        if (!matchedTerms.isEmpty() && hits.size() > 1) {
            for (GdKbChunk c : hits) {
                double boost = c.getScore() == null ? 0.0 : c.getScore();
                String hd = (c.getTitle() == null ? "" : c.getTitle()) + " " + (c.getKeywords() == null ? "" : c.getKeywords());
                for (String t : matchedTerms) {
                    if (hd.contains(t)) boost += 3.0;
                    if (c.getContent() != null && c.getContent().contains(t)) boost += 1.0;
                }
                c.setScore(boost);
            }
            hits.sort(Comparator.comparingDouble((GdKbChunk c) -> -(c.getScore() == null ? 0.0 : c.getScore())));
        }
        return hits.stream().limit(cap).toList();
    }

    /** 管理员一键重新切分文档生成知识切片 */
    @Transactional(rollbackFor = Exception.class)
    public int reindexDoc(Long docId) {
        GdKbDoc doc = docMapper.selectById(docId);
        if (doc == null) throw new BizException("文档不存在");
        String body = doc.getContentMd() == null ? "" : doc.getContentMd().replace("\r\n", "\n").trim();
        if (body.isEmpty()) throw new BizException("文档正文为空，无法切片");

        chunkMapper.delete(new LambdaQueryWrapper<GdKbChunk>().eq(GdKbChunk::getDocId, docId));
        String curChap = "总览";
        String curTitle = doc.getTitle().length() > 60 ? doc.getTitle().substring(0, 60) : doc.getTitle();
        String curClause = "";
        StringBuilder buf = new StringBuilder();
        int sort = 1;
        int maxLen = body.length() > 20000 ? 780 : 520;

        for (String raw : body.split("\n")) {
            String s = raw.trim();
            if (s.isEmpty()) continue;
            Matcher mCh = CHAP_RE.matcher(s);
            if (mCh.find() && s.length() <= 45) {
                if (buf.length() >= 100) {
                    insertChunk(doc, curChap, curClause, curTitle, buf.toString(), sort++);
                    buf.setLength(0);
                }
                curChap = mCh.group(1).trim();
                curTitle = s.replaceFirst("^#{1,3}\\s+", "");
                curClause = "";
                buf.append(s).append('\n');
                continue;
            }
            if (HEAD_RE.matcher(s).matches() && s.length() <= 50) {
                if (buf.length() >= 150) {
                    insertChunk(doc, curChap, curClause, curTitle, buf.toString(), sort++);
                    buf.setLength(0);
                }
                String ch = s.replaceFirst("^#{1,3}\\s+", "").trim();
                Matcher mc = CLAUSE_RE.matcher(ch);
                if (mc.find()) curClause = mc.group(1);
                curTitle = ch.length() > 90 ? ch.substring(0, 90) : ch;
                buf.append(ch).append('\n');
                continue;
            }
            if (buf.length() + s.length() > maxLen && buf.length() >= 160) {
                insertChunk(doc, curChap, curClause, curTitle, buf.toString(), sort++);
                buf.setLength(0);
            }
            buf.append(s).append('\n');
        }
        if (buf.length() >= 20) {
            insertChunk(doc, curChap, curClause, curTitle, buf.toString(), sort++);
        }
        int total = sort - 1;
        docMapper.update(null, new LambdaUpdateWrapper<GdKbDoc>()
                .eq(GdKbDoc::getId, docId).set(GdKbDoc::getChunkCount, total));
        return total;
    }

    private void insertChunk(GdKbDoc doc, String chap, String clause, String title, String content, int sort) {
        String txt = content.trim();
        if (txt.length() > 1600) txt = txt.substring(0, 1600);
        String cl = clause;
        if (cl == null || cl.isBlank()) {
            Matcher m = CLAUSE_RE.matcher(title + " " + txt.substring(0, Math.min(60, txt.length())));
            cl = m.find() ? m.group(1) : ("节选#" + sort);
        }
        String blob = title + " " + txt;
        String kws = DOMAIN_TERMS.stream().filter(blob::contains).limit(12).collect(Collectors.joining(","));
        GdKbChunk c = new GdKbChunk();
        c.setDocId(doc.getId());
        c.setCategoryId(doc.getCategoryId());
        c.setRulePack(doc.getRulePack() == null ? "COMMON" : doc.getRulePack());
        c.setChapter(chap.length() > 95 ? chap.substring(0, 95) : chap);
        c.setClauseNo(cl.length() > 45 ? cl.substring(0, 45) : cl);
        c.setTitle(title.length() > 130 ? title.substring(0, 130) : title);
        c.setContent(txt);
        c.setKeywords(kws);
        c.setSort(sort);
        c.setStatus(0);
        chunkMapper.insert(c);
    }

    /** 原子浏览+1 / 点赞+1 / 分享+1 */
    public void incCounter(Long docId, String field) {
        String col = switch (field) {
            case "like" -> "like_count";
            case "share" -> "share_count";
            default -> "view_count";
        };
        docMapper.update(null, new LambdaUpdateWrapper<GdKbDoc>()
                .eq(GdKbDoc::getId, docId).setSql(col + " = IFNULL(" + col + ",0) + 1"));
    }

    /** 提交科普答题并按每日上限发放不可提现掼豆 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submitQuiz(Long memberId, Long quizId, String chosen) {
        if (chosen == null || !List.of("A", "B", "C", "D").contains(chosen.trim().toUpperCase())) {
            throw new BizException("请选择有效选项（A/B/C/D）");
        }
        GdKbQuiz q = quizMapper.selectById(quizId);
        if (q == null || !Integer.valueOf(0).equals(q.getStatus())) throw new BizException("题目不存在或已停用");
        String ans = chosen.trim().toUpperCase();
        boolean ok = ans.equalsIgnoreCase(q.getAnswer());
        LocalDate today = LocalDate.now();
        int dailyLimit = (int) configService.getLong("gd.kb.quizDailyLimit", 3L);
        int defBeans = (int) configService.getLong("gd.kb.quizBeans", 5L);

        GdKbQuizLog exist = quizLogMapper.selectOne(new LambdaQueryWrapper<GdKbQuizLog>()
                .eq(GdKbQuizLog::getMemberId, memberId)
                .eq(GdKbQuizLog::getQuizId, quizId)
                .eq(GdKbQuizLog::getAnswerDate, today));
        int awarded = 0;
        String tip;
        if (exist != null) {
            tip = ok ? "今日已作答过本题（回答正确，不重复发豆）" : "回答不正确，再看看解析吧";
        } else {
            long rewardedToday = quizLogMapper.selectCount(new LambdaQueryWrapper<GdKbQuizLog>()
                    .eq(GdKbQuizLog::getMemberId, memberId)
                    .eq(GdKbQuizLog::getAnswerDate, today)
                    .gt(GdKbQuizLog::getBeansAwarded, 0));
            if (ok && rewardedToday < dailyLimit) {
                awarded = q.getBeanReward() != null && q.getBeanReward() > 0 ? q.getBeanReward() : defBeans;
                beanService.change(memberId, awarded, BeanService.S_TASK, "KB_QUIZ", quizId, "知识库每日一题答对奖励");
                tip = "回答正确！已发放 +" + awarded + " 掼豆";
            } else if (ok) {
                tip = "回答正确！今日领豆已达上限（" + dailyLimit + " 题），可继续免费刷题";
            } else {
                tip = "回答错误，正确答案是 " + q.getAnswer();
            }
            GdKbQuizLog log = new GdKbQuizLog();
            log.setMemberId(memberId); log.setQuizId(quizId); log.setChosen(ans);
            log.setIsCorrect(ok ? 1 : 0); log.setBeansAwarded(awarded); log.setAnswerDate(today);
            quizLogMapper.insert(log);
        }
        long doneToday = quizLogMapper.selectCount(new LambdaQueryWrapper<GdKbQuizLog>()
                .eq(GdKbQuizLog::getMemberId, memberId).eq(GdKbQuizLog::getAnswerDate, today)
                .gt(GdKbQuizLog::getBeansAwarded, 0));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("correct", ok);
        res.put("answer", q.getAnswer());
        res.put("explanation", q.getExplanation());
        res.put("beansAwarded", awarded);
        res.put("rewardedToday", doneToday);
        res.put("dailyLimit", dailyLimit);
        res.put("tip", tip);
        res.put("docId", q.getDocId());
        res.put("clauseNo", q.getClauseNo());
        return res;
    }

    /** 4 套主流掼蛋积分试算器（单局升级 / 轮次大分 / 淮安国标精细分 / 民间个人分） */
    public Map<String, Object> calcScore(String levelA, String levelB, String finishCombo) {
        int a = EventProService.levelToScore(levelA == null ? "2" : levelA);
        int b = EventProService.levelToScore(levelB == null ? "2" : levelB);
        int netA = a - b, netB = b - a;
        boolean passA = "A+".equalsIgnoreCase(levelA);
        boolean passB = "A+".equalsIgnoreCase(levelB);

        // 1. 单局升级 (+3 / +2 / +1)
        int up = switch (finishCombo == null ? "12" : finishCombo) {
            case "12" -> 3;
            case "13" -> 2;
            default -> 1;
        };
        // 2. 轮次大分 (2 / 1 / 0)
        int bigA = a > b ? 2 : a == b ? 1 : 0;
        int bigB = b > a ? 2 : a == b ? 1 : 0;
        // 3. 淮安国标精细积分（过A=102 / 领先=100 / 平=50 / 负=0 + 牌级分[2..14] + 级差分）
        int cardA = Math.min(14, a), cardB = Math.min(14, b);
        int haBaseA = passA ? 102 : (a > b ? 100 : (a == b ? 50 : 0));
        int haBaseB = passB ? 102 : (b > a ? 100 : (a == b ? 50 : 0));
        int haA = haBaseA + cardA + netA;
        int haB = haBaseB + cardB + netB;
        // 4. 民间简易个人积分 (+3/+1/-1/-3)
        Map<String, Integer> folk = Map.of("头游", 3, "二游", 1, "三游", -1, "末游", -3);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("levelA", levelA); out.put("levelB", levelB);
        out.put("scoreA", a); out.put("scoreB", b);
        out.put("netA", netA); out.put("netB", netB);
        out.put("singleUpgrade", Map.of("combo", finishCombo == null ? "12" : finishCombo, "upgrade", up,
                "label", up == 3 ? "双上（头+二游）升 3 级" : up == 2 ? "单下（头+三游）升 2 级" : "头+末游 升 1 级"));
        out.put("roundBig", Map.of("pointA", bigA, "pointB", bigB, "netA", netA, "netB", netB));
        out.put("huaian", Map.of("totalA", haA, "totalB", haB,
                "formulaA", haBaseA + " + " + cardA + " + (" + netA + ") = " + haA,
                "formulaB", haBaseB + " + " + cardB + " + (" + netB + ") = " + haB));
        out.put("folkIndividual", folk);
        return out;
    }
}
