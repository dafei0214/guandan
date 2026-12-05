package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.core.PageResult;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * v3.1 掼蛋多专区论坛与版主治理核心服务：
 * - 专区列表/加入/退出/版主委任
 * - 发帖（校验必须先加入专区、仅版主发帖、禁言拦截、敏感词合规检查）
 * - 二级楼中楼评论（锁评/禁言校验；沉底帖新回复不顶起！）
 * - 点赞 / 收藏防重
 * - 专区管理员（版主）与超管治理：置顶(专区/全站)、沉底、加精(+20掼豆且防重复发)、锁评、删帖/恢复、删评论、禁言/解禁 + 全程审计日志
 * - 默认排序：pin_level DESC, is_sunk ASC, last_reply_time DESC, id DESC
 */
@Service
@RequiredArgsConstructor
public class ForumService {
    private final GdForumZoneMapper zoneMapper;
    private final GdForumZoneMemberMapper zmMapper;
    private final GdForumPostMapper postMapper;
    private final GdForumCommentMapper commentMapper;
    private final GdForumReactMapper reactMapper;
    private final GdForumModLogMapper modLogMapper;
    private final GdMemberMapper memberMapper;
    private final ComplianceService complianceService;
    private final BeanService beanService;
    private final NotifyService notifyService;
    private final ConfigService configService;

    /** 列出所有正常专区，并标记当前用户加入状态与版主角色 */
    public List<GdForumZone> listZones(Long uid) {
        List<GdForumZone> zones = zoneMapper.selectList(new LambdaQueryWrapper<GdForumZone>()
                .eq(GdForumZone::getStatus, 0).orderByAsc(GdForumZone::getSort, GdForumZone::getId));
        if (uid != null && !zones.isEmpty()) {
            Map<Long, GdForumZoneMember> mm = zmMapper.selectList(new LambdaQueryWrapper<GdForumZoneMember>()
                            .eq(GdForumZoneMember::getMemberId, uid).eq(GdForumZoneMember::getJoinStatus, 1))
                    .stream().collect(Collectors.toMap(GdForumZoneMember::getZoneId, x -> x, (a, b) -> a));
            for (GdForumZone z : zones) {
                GdForumZoneMember m = mm.get(z.getId());
                z.setJoined(m != null);
                z.setMyRole(m == null ? 0 : (m.getRole() == null ? 0 : m.getRole()));
            }
        } else {
            zones.forEach(z -> { z.setJoined(false); z.setMyRole(0); });
        }
        return zones;
    }

    /** 专区详情 + 版主团队 */
    public Map<String, Object> zoneDetail(Long zoneId, Long uid) {
        GdForumZone z = zoneMapper.selectById(zoneId);
        if (z == null || !Integer.valueOf(0).equals(z.getStatus())) throw new BizException("专区不存在或已停用");
        GdForumZoneMember my = uid == null ? null : zmMapper.selectOne(new LambdaQueryWrapper<GdForumZoneMember>()
                .eq(GdForumZoneMember::getZoneId, zoneId).eq(GdForumZoneMember::getMemberId, uid));
        z.setJoined(my != null && Integer.valueOf(1).equals(my.getJoinStatus()));
        z.setMyRole(my != null && Integer.valueOf(1).equals(my.getJoinStatus()) ? nz(my.getRole()) : 0);

        List<GdForumZoneMember> mods = zmMapper.selectList(new LambdaQueryWrapper<GdForumZoneMember>()
                .eq(GdForumZoneMember::getZoneId, zoneId).eq(GdForumZoneMember::getJoinStatus, 1)
                .ge(GdForumZoneMember::getRole, 1).orderByDesc(GdForumZoneMember::getRole).orderByAsc(GdForumZoneMember::getId));
        fillZoneMembers(mods);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("zone", z);
        res.put("moderators", mods);
        res.put("muted", my != null && my.getMuteUntil() != null && my.getMuteUntil().isAfter(LocalDateTime.now()));
        res.put("muteUntil", my == null ? null : my.getMuteUntil());
        return res;
    }

    /** 加入 / 退出专区 */
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleJoinZone(Long zoneId, Long uid) {
        GdForumZone z = zoneMapper.selectById(zoneId);
        if (z == null || !Integer.valueOf(0).equals(z.getStatus())) throw new BizException("专区不存在");
        GdForumZoneMember exist = zmMapper.selectOne(new LambdaQueryWrapper<GdForumZoneMember>()
                .eq(GdForumZoneMember::getZoneId, zoneId).eq(GdForumZoneMember::getMemberId, uid));
        if (exist != null && Integer.valueOf(1).equals(exist.getJoinStatus())) {
            if (nz(exist.getRole()) >= 2) throw new BizException("首席版主请先联系管理员卸任后再退出专区");
            zmMapper.deleteById(exist.getId());
            zoneMapper.update(null, new LambdaUpdateWrapper<GdForumZone>()
                    .eq(GdForumZone::getId, zoneId).setSql("member_count = GREATEST(0, IFNULL(member_count,0) - 1)"));
            return false;
        }
        if (exist != null && Integer.valueOf(3).equals(exist.getJoinStatus())) {
            throw new BizException("您已被移出该专区，请联系版主恢复");
        }
        if (exist == null) {
            GdForumZoneMember nm = new GdForumZoneMember();
            nm.setZoneId(zoneId); nm.setMemberId(uid); nm.setRole(0);
            nm.setJoinStatus(1); nm.setJoinTime(LocalDateTime.now());
            zmMapper.insert(nm);
        } else {
            zmMapper.update(null, new LambdaUpdateWrapper<GdForumZoneMember>()
                    .eq(GdForumZoneMember::getId, exist.getId())
                    .set(GdForumZoneMember::getJoinStatus, 1).set(GdForumZoneMember::getJoinTime, LocalDateTime.now()));
        }
        zoneMapper.update(null, new LambdaUpdateWrapper<GdForumZone>()
                .eq(GdForumZone::getId, zoneId).setSql("member_count = IFNULL(member_count,0) + 1"));
        return true;
    }

    /** 帖子分页流（严格排序：pin_level DESC, is_sunk ASC, last_reply_time DESC, id DESC） */
    public PageResult<GdForumPost> listPosts(Long zoneId, String tab, String keyword, Long uid, long pageNum, long pageSize) {
        long ps = Math.min(Math.max(1, pageSize), 50);
        LambdaQueryWrapper<GdForumPost> qw = new LambdaQueryWrapper<GdForumPost>().eq(GdForumPost::getStatus, 0);
        if (zoneId != null && zoneId > 0) qw.eq(GdForumPost::getZoneId, zoneId);
        if ("essence".equalsIgnoreCase(tab)) {
            qw.eq(GdForumPost::getIsEssence, 1);
        } else if ("mine".equalsIgnoreCase(tab)) {
            if (uid == null) return PageResult.of(new Page<>(Math.max(1, pageNum), ps));
            List<Long> myZids = zmMapper.selectList(new LambdaQueryWrapper<GdForumZoneMember>()
                            .eq(GdForumZoneMember::getMemberId, uid).eq(GdForumZoneMember::getJoinStatus, 1))
                    .stream().map(GdForumZoneMember::getZoneId).toList();
            if (myZids.isEmpty()) return PageResult.of(new Page<>(Math.max(1, pageNum), ps));
            qw.in(GdForumPost::getZoneId, myZids);
        } else if ("myPosts".equalsIgnoreCase(tab)) {
            if (uid == null) return PageResult.of(new Page<>(Math.max(1, pageNum), ps));
            qw.eq(GdForumPost::getMemberId, uid);
        } else if ("fav".equalsIgnoreCase(tab)) {
            if (uid == null) return PageResult.of(new Page<>(Math.max(1, pageNum), ps));
            List<Long> fids = reactMapper.selectList(new LambdaQueryWrapper<GdForumReact>()
                            .eq(GdForumReact::getMemberId, uid).eq(GdForumReact::getTargetType, 1).eq(GdForumReact::getReactType, 2))
                    .stream().map(GdForumReact::getTargetId).toList();
            if (fids.isEmpty()) return PageResult.of(new Page<>(Math.max(1, pageNum), ps));
            qw.in(GdForumPost::getId, fids);
        }
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            qw.and(w -> w.like(GdForumPost::getTitle, k).or().like(GdForumPost::getContent, k).or().like(GdForumPost::getTags, k));
        }
        if ("latest".equalsIgnoreCase(tab)) {
            qw.orderByAsc(GdForumPost::getIsSunk).orderByDesc(GdForumPost::getCreateTime, GdForumPost::getId);
        } else if (zoneId != null && zoneId > 0) {
            // 专区流：全站置顶(2) > 专区置顶(1) > 正常按最新回复 > 沉底(1)
            qw.orderByDesc(GdForumPost::getPinLevel).orderByAsc(GdForumPost::getIsSunk)
              .orderByDesc(GdForumPost::getLastReplyTime, GdForumPost::getId);
        } else {
            // 全站广场：全站置顶(2)优先，不让单专区置顶霸占全站
            qw.last("ORDER BY (pin_level = 2) DESC, is_sunk ASC, last_reply_time DESC, id DESC");
        }
        Page<GdForumPost> p = postMapper.selectPage(new Page<>(Math.max(1, pageNum), ps), qw);
        fillPosts(p.getRecords(), uid);
        return PageResult.of(p);
    }

    /** 帖子详情 + 二级楼中楼评论 + 当前用户版主权限 */
    public Map<String, Object> postDetail(Long postId, Long uid) {
        GdForumPost post = postMapper.selectById(postId);
        if (post == null || !Integer.valueOf(0).equals(post.getStatus())) throw new BizException("帖子不存在或已被删除");
        postMapper.update(null, new LambdaUpdateWrapper<GdForumPost>()
                .eq(GdForumPost::getId, postId).setSql("view_count = IFNULL(view_count,0) + 1"));
        post.setViewCount(nz(post.getViewCount()) + 1);
        fillPosts(List.of(post), uid);

        GdForumZone zone = zoneMapper.selectById(post.getZoneId());
        int myRole = 0;
        boolean joined = false;
        if (uid != null) {
            GdForumZoneMember zm = zmMapper.selectOne(new LambdaQueryWrapper<GdForumZoneMember>()
                    .eq(GdForumZoneMember::getZoneId, post.getZoneId()).eq(GdForumZoneMember::getMemberId, uid)
                    .eq(GdForumZoneMember::getJoinStatus, 1));
            if (zm != null) { joined = true; myRole = nz(zm.getRole()); }
        }

        List<GdForumComment> all = commentMapper.selectList(new LambdaQueryWrapper<GdForumComment>()
                .eq(GdForumComment::getPostId, postId).eq(GdForumComment::getStatus, 0)
                .orderByAsc(GdForumComment::getId));
        fillComments(all, post.getZoneId(), uid);
        List<GdForumComment> roots = new ArrayList<>();
        Map<Long, List<GdForumComment>> childMap = new HashMap<>();
        for (GdForumComment c : all) {
            if (c.getRootId() == null || c.getRootId() == 0L) {
                c.setReplies(new ArrayList<>());
                roots.add(c);
            } else {
                childMap.computeIfAbsent(c.getRootId(), k -> new ArrayList<>()).add(c);
            }
        }
        for (GdForumComment r : roots) r.setReplies(childMap.getOrDefault(r.getId(), List.of()));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("post", post);
        res.put("zone", zone);
        res.put("joined", joined);
        res.put("myRole", myRole);
        res.put("canModerate", myRole >= 1);
        res.put("isAuthor", uid != null && uid.equals(post.getMemberId()));
        res.put("comments", roots);
        return res;
    }

    /** 发帖（必须先加入专区、校验仅版主发帖、禁言、合规敏感词） */
    @Transactional(rollbackFor = Exception.class)
    public GdForumPost publishPost(Long uid, Long zoneId, String title, String content, String tags, String imagesJson, String refType, Long refId) {
        if (zoneId == null) throw new BizException("请选择要发布的专区");
        if (title == null || title.trim().length() < 2) throw new BizException("标题至少 2 个字");
        if (content == null || content.trim().length() < 4) throw new BizException("正文至少 4 个字");
        complianceService.check(title, content, tags);

        GdForumZone z = zoneMapper.selectById(zoneId);
        if (z == null || !Integer.valueOf(0).equals(z.getStatus())) throw new BizException("专区不存在或已停用");
        GdForumZoneMember zm = assertCanSpeak(z, uid, true);
        if (Integer.valueOf(1).equals(z.getPostMode()) && (zm == null || nz(zm.getRole()) < 1)) {
            throw new BizException(403, "「" + z.getName() + "」仅限官方与版主发帖，欢迎参与回复讨论");
        }

        GdForumPost p = new GdForumPost();
        p.setZoneId(zoneId); p.setMemberId(uid);
        p.setTitle(title.trim()); p.setContent(content.trim());
        p.setTags(tags == null ? "" : tags.trim());
        p.setImagesJson(imagesJson);
        p.setRefType(refType == null ? "" : refType.trim());
        p.setRefId(refId);
        p.setPinLevel(0); p.setIsSunk(0); p.setIsEssence(0); p.setIsLocked(0); p.setEssenceRewarded(0);
        p.setViewCount(0); p.setLikeCount(0); p.setCommentCount(0); p.setFavCount(0);
        p.setLastReplyTime(LocalDateTime.now());
        p.setStatus(0);
        postMapper.insert(p);

        zoneMapper.update(null, new LambdaUpdateWrapper<GdForumZone>()
                .eq(GdForumZone::getId, zoneId).setSql("post_count = IFNULL(post_count,0) + 1"));
        return p;
    }

    /** 发表评论 / 二级楼中楼回复（沉底帖不顶起 last_reply_time！） */
    @Transactional(rollbackFor = Exception.class)
    public GdForumComment reply(Long uid, Long postId, String content, Long parentId) {
        if (content == null || content.trim().isEmpty()) throw new BizException("回复内容不能为空");
        if (content.trim().length() > 800) throw new BizException("回复请控制在 800 字以内");
        complianceService.check(content);

        GdForumPost p = postMapper.selectById(postId);
        if (p == null || !Integer.valueOf(0).equals(p.getStatus())) throw new BizException("帖子不存在或已删除");
        if (Integer.valueOf(1).equals(p.getIsLocked())) throw new BizException("该帖已被版主锁定，暂不允许新回复");
        GdForumZone z = zoneMapper.selectById(p.getZoneId());
        assertCanSpeak(z, uid, false);

        long rootId = 0L;
        long pid = 0L;
        Long replyTo = null;
        int floorNo;
        if (parentId != null && parentId > 0) {
            GdForumComment parent = commentMapper.selectById(parentId);
            if (parent == null || !postId.equals(parent.getPostId()) || !Integer.valueOf(0).equals(parent.getStatus())) {
                throw new BizException("被回复的评论不存在");
            }
            pid = parent.getId();
            rootId = (parent.getRootId() == null || parent.getRootId() == 0L) ? parent.getId() : parent.getRootId();
            replyTo = parent.getMemberId();
            floorNo = nz(parent.getFloorNo());
        } else {
            long rc = commentMapper.selectCount(new LambdaQueryWrapper<GdForumComment>()
                    .eq(GdForumComment::getPostId, postId).eq(GdForumComment::getRootId, 0L));
            floorNo = (int) rc + 1;
        }

        GdForumComment c = new GdForumComment();
        c.setPostId(postId); c.setZoneId(p.getZoneId()); c.setMemberId(uid);
        c.setRootId(rootId); c.setParentId(pid); c.setReplyToMemberId(replyTo);
        c.setContent(content.trim()); c.setFloorNo(floorNo); c.setLikeCount(0); c.setStatus(0);
        commentMapper.insert(c);

        LambdaUpdateWrapper<GdForumPost> uw = new LambdaUpdateWrapper<GdForumPost>()
                .eq(GdForumPost::getId, postId).setSql("comment_count = IFNULL(comment_count,0) + 1");
        // 核心规则：沉底帖新回复不再顶起！
        if (!Integer.valueOf(1).equals(p.getIsSunk())) {
            uw.set(GdForumPost::getLastReplyTime, LocalDateTime.now());
        }
        postMapper.update(null, uw);

        Long notifyTarget = replyTo != null ? replyTo : p.getMemberId();
        if (notifyTarget != null && !notifyTarget.equals(uid)) {
            notifyService.send(notifyTarget, NotifyService.TYPE_SOCIAL, "论坛收到新回复",
                    "帖子《" + cut(p.getTitle(), 24) + "》有新回复：" + cut(c.getContent(), 40), postId, false);
        }
        fillComments(List.of(c), p.getZoneId(), uid);
        return c;
    }

    /** 点赞 / 收藏切换（targetType: 1帖 2评; reactType: 1赞 2藏） */
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleReact(Long uid, int targetType, Long targetId, int reactType) {
        GdForumReact exist = reactMapper.selectOne(new LambdaQueryWrapper<GdForumReact>()
                .eq(GdForumReact::getTargetType, targetType).eq(GdForumReact::getTargetId, targetId)
                .eq(GdForumReact::getMemberId, uid).eq(GdForumReact::getReactType, reactType));
        boolean on;
        if (exist != null) {
            reactMapper.deleteById(exist.getId());
            on = false;
        } else {
            GdForumReact r = new GdForumReact();
            r.setTargetType(targetType); r.setTargetId(targetId); r.setMemberId(uid); r.setReactType(reactType);
            reactMapper.insert(r);
            on = true;
        }
        String delta = on ? " + 1" : " - 1";
        if (targetType == 1) {
            String col = reactType == 2 ? "fav_count" : "like_count";
            postMapper.update(null, new LambdaUpdateWrapper<GdForumPost>()
                    .eq(GdForumPost::getId, targetId).setSql(col + " = GREATEST(0, IFNULL(" + col + ",0)" + delta + ")"));
        } else {
            commentMapper.update(null, new LambdaUpdateWrapper<GdForumComment>()
                    .eq(GdForumComment::getId, targetId).setSql("like_count = GREATEST(0, IFNULL(like_count,0)" + delta + ")"));
        }
        return on;
    }

    /** ⭐ 帖子治理统一执行（版主 & 平台超管共用，全程写审计日志 + 站内信通知作者） */
    @Transactional(rollbackFor = Exception.class)
    public GdForumPost moderatePost(Long postId, String action, String reason, Long operatorId, boolean isAdmin) {
        GdForumPost p = postMapper.selectById(postId);
        if (p == null) throw new BizException("帖子不存在");
        String act = action == null ? "" : action.trim().toUpperCase();
        if (!isAdmin) {
            if ("DELETE_SELF".equals(act)) {
                if (!operatorId.equals(p.getMemberId())) throw new BizException(403, "仅作者本人可删除");
            } else {
                assertZoneMod(p.getZoneId(), operatorId);
                if ("PIN_GLOBAL".equals(act)) throw new BizException(403, "全站置顶仅限平台管理员操作");
            }
        }
        String note = reason == null ? "" : cut(reason.trim(), 180);
        LambdaUpdateWrapper<GdForumPost> uw = new LambdaUpdateWrapper<GdForumPost>().eq(GdForumPost::getId, postId);
        switch (act) {
            case "PIN" -> { uw.set(GdForumPost::getPinLevel, 1).set(GdForumPost::getIsSunk, 0); }
            case "PIN_GLOBAL" -> { uw.set(GdForumPost::getPinLevel, 2).set(GdForumPost::getIsSunk, 0); }
            case "UNPIN" -> { uw.set(GdForumPost::getPinLevel, 0); }
            case "SINK" -> { uw.set(GdForumPost::getIsSunk, 1).set(GdForumPost::getPinLevel, 0); }
            case "UNSINK" -> { uw.set(GdForumPost::getIsSunk, 0).set(GdForumPost::getLastReplyTime, LocalDateTime.now()); }
            case "ESSENCE" -> {
                uw.set(GdForumPost::getIsEssence, 1);
                if (!Integer.valueOf(1).equals(p.getEssenceRewarded())) {
                    int bonus = (int) configService.getLong("gd.forum.essenceBeans", 20L);
                    if (bonus > 0) {
                        beanService.change(p.getMemberId(), bonus, BeanService.S_TASK, "FORUM_ESSENCE", postId,
                                "帖子《" + cut(p.getTitle(), 20) + "》被加精奖励");
                        notifyService.send(p.getMemberId(), NotifyService.TYPE_SOCIAL, "恭喜！帖子被设为精华",
                                "您的帖子《" + cut(p.getTitle(), 24) + "》已被版主加精，奖励 +" + bonus + " 掼豆！", postId, false);
                    }
                    uw.set(GdForumPost::getEssenceRewarded, 1);
                }
            }
            case "UNESSENCE" -> { uw.set(GdForumPost::getIsEssence, 0); }
            case "LOCK" -> { uw.set(GdForumPost::getIsLocked, 1); }
            case "UNLOCK" -> { uw.set(GdForumPost::getIsLocked, 0); }
            case "DELETE_SELF" -> {
                uw.set(GdForumPost::getStatus, 1).set(GdForumPost::getDelReason, "作者自删");
                if (Integer.valueOf(0).equals(p.getStatus())) decZonePostCount(p.getZoneId());
            }
            case "DELETE_POST" -> {
                if (note.isEmpty()) note = isAdmin ? "违反社区规范，平台屏蔽" : "版主依规删除";
                uw.set(GdForumPost::getStatus, isAdmin ? 3 : 2).set(GdForumPost::getDelReason, note);
                if (Integer.valueOf(0).equals(p.getStatus())) decZonePostCount(p.getZoneId());
                notifyService.send(p.getMemberId(), NotifyService.TYPE_SOCIAL, "帖子已被处理",
                        "您的帖子《" + cut(p.getTitle(), 24) + "》已被" + (isAdmin ? "平台屏蔽" : "版主删除") + "，原因：" + note, postId, false);
            }
            case "RESTORE_POST" -> {
                uw.set(GdForumPost::getStatus, 0).set(GdForumPost::getDelReason, "");
                if (!Integer.valueOf(0).equals(p.getStatus())) {
                    zoneMapper.update(null, new LambdaUpdateWrapper<GdForumZone>()
                            .eq(GdForumZone::getId, p.getZoneId()).setSql("post_count = IFNULL(post_count,0) + 1"));
                }
            }
            default -> throw new BizException("不支持的操作类型：" + act);
        }
        postMapper.update(null, uw);
        writeLog(p.getZoneId(), operatorId, isAdmin ? "admin" : ("DELETE_SELF".equals(act) ? "user" : "mod"), act, "post", postId, note);
        return postMapper.selectById(postId);
    }

    /** 删除单条评论（作者自删 / 版主删除 / 平台管理员） */
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId, String reason, Long operatorId, boolean isAdmin) {
        GdForumComment c = commentMapper.selectById(commentId);
        if (c == null || !Integer.valueOf(0).equals(c.getStatus())) throw new BizException("评论不存在或已删除");
        boolean self = !isAdmin && operatorId.equals(c.getMemberId());
        if (!isAdmin && !self) assertZoneMod(c.getZoneId(), operatorId);
        String note = reason == null || reason.isBlank() ? (self ? "作者自删" : "版主依规删除") : cut(reason.trim(), 160);
        commentMapper.update(null, new LambdaUpdateWrapper<GdForumComment>()
                .eq(GdForumComment::getId, commentId)
                .set(GdForumComment::getStatus, self ? 1 : 2).set(GdForumComment::getDelReason, note));
        postMapper.update(null, new LambdaUpdateWrapper<GdForumPost>()
                .eq(GdForumPost::getId, c.getPostId()).setSql("comment_count = GREATEST(0, IFNULL(comment_count,0) - 1)"));
        writeLog(c.getZoneId(), operatorId, isAdmin ? "admin" : (self ? "user" : "mod"), "DELETE_COMMENT", "comment", commentId, note);
    }

    /** 专区禁言 / 解禁成员（days <= 0 表示解禁） */
    @Transactional(rollbackFor = Exception.class)
    public void muteMember(Long zoneId, Long targetMemberId, int days, String reason, Long operatorId, boolean isAdmin) {
        if (!isAdmin) {
            GdForumZoneMember op = assertZoneMod(zoneId, operatorId);
            if (operatorId.equals(targetMemberId)) throw new BizException("不能禁言自己");
            GdForumZoneMember tgt = zmMapper.selectOne(new LambdaQueryWrapper<GdForumZoneMember>()
                    .eq(GdForumZoneMember::getZoneId, zoneId).eq(GdForumZoneMember::getMemberId, targetMemberId));
            if (tgt != null && nz(tgt.getRole()) >= nz(op.getRole())) throw new BizException(403, "不能禁言同级或更高级别版主");
        }
        GdForumZoneMember zm = zmMapper.selectOne(new LambdaQueryWrapper<GdForumZoneMember>()
                .eq(GdForumZoneMember::getZoneId, zoneId).eq(GdForumZoneMember::getMemberId, targetMemberId));
        LocalDateTime until = days > 0 ? LocalDateTime.now().plusDays(Math.min(days, 3650)) : null;
        if (zm == null) {
            zm = new GdForumZoneMember();
            zm.setZoneId(zoneId); zm.setMemberId(targetMemberId); zm.setRole(0); zm.setJoinStatus(1);
            zm.setMuteUntil(until); zm.setMuteReason(reason == null ? "" : cut(reason, 180));
            zmMapper.insert(zm);
        } else {
            zmMapper.update(null, new LambdaUpdateWrapper<GdForumZoneMember>()
                    .eq(GdForumZoneMember::getId, zm.getId())
                    .set(GdForumZoneMember::getMuteUntil, until)
                    .set(GdForumZoneMember::getMuteReason, days > 0 ? cut(reason == null ? "违反专区规范" : reason, 180) : ""));
        }
        writeLog(zoneId, operatorId, isAdmin ? "admin" : "mod", days > 0 ? "MUTE" : "UNMUTE", "member", targetMemberId,
                days > 0 ? ("禁言 " + days + " 天：" + (reason == null ? "" : reason)) : "解除禁言");
        if (days > 0) {
            GdForumZone z = zoneMapper.selectById(zoneId);
            notifyService.send(targetMemberId, NotifyService.TYPE_SOCIAL, "专区禁言通知",
                    "您在「" + (z == null ? "论坛专区" : z.getName()) + "」被禁言 " + days + " 天。原因：" + (reason == null ? "违反规范" : reason), zoneId, false);
        }
    }

    /** 管理员指派/撤销专区版主（role: 0普通成员 1普通版主 2首席版主） */
    @Transactional(rollbackFor = Exception.class)
    public void setModerator(Long zoneId, Long memberId, int role, Long adminId) {
        if (zoneMapper.selectById(zoneId) == null) throw new BizException("专区不存在");
        if (memberMapper.selectById(memberId) == null) throw new BizException("会员不存在（ID: " + memberId + "）");
        int r = Math.max(0, Math.min(2, role));
        GdForumZoneMember zm = zmMapper.selectOne(new LambdaQueryWrapper<GdForumZoneMember>()
                .eq(GdForumZoneMember::getZoneId, zoneId).eq(GdForumZoneMember::getMemberId, memberId));
        if (zm == null) {
            zm = new GdForumZoneMember();
            zm.setZoneId(zoneId); zm.setMemberId(memberId); zm.setRole(r); zm.setJoinStatus(1);
            zm.setJoinTime(LocalDateTime.now());
            zmMapper.insert(zm);
            zoneMapper.update(null, new LambdaUpdateWrapper<GdForumZone>()
                    .eq(GdForumZone::getId, zoneId).setSql("member_count = IFNULL(member_count,0) + 1"));
        } else {
            zmMapper.update(null, new LambdaUpdateWrapper<GdForumZoneMember>()
                    .eq(GdForumZoneMember::getId, zm.getId()).set(GdForumZoneMember::getRole, r).set(GdForumZoneMember::getJoinStatus, 1));
        }
        String label = r == 2 ? "首席版主" : r == 1 ? "普通版主" : "普通成员";
        writeLog(zoneId, adminId, "admin", "SET_MOD", "member", memberId, "调整角色为：" + label);
    }

    /** 举报帖子/评论（写入审计日志供版主与平台核查） */
    public void report(Long uid, String targetType, Long targetId, String reason) {
        Long zid = 0L;
        if ("post".equals(targetType)) {
            GdForumPost p = postMapper.selectById(targetId);
            if (p != null) zid = p.getZoneId();
        } else if ("comment".equals(targetType)) {
            GdForumComment c = commentMapper.selectById(targetId);
            if (c != null) zid = c.getZoneId();
        }
        writeLog(zid, uid, "user", "REPORT", targetType, targetId, reason == null || reason.isBlank() ? "用户举报违规内容" : cut(reason, 200));
    }

    public List<GdForumZoneMember> listZoneMembers(Long zoneId) {
        List<GdForumZoneMember> l = zmMapper.selectList(new LambdaQueryWrapper<GdForumZoneMember>()
                .eq(GdForumZoneMember::getZoneId, zoneId).eq(GdForumZoneMember::getJoinStatus, 1)
                .orderByDesc(GdForumZoneMember::getRole).orderByAsc(GdForumZoneMember::getId));
        fillZoneMembers(l);
        return l;
    }

    private GdForumZoneMember assertCanSpeak(GdForumZone z, Long uid, boolean isPost) {
        GdForumZoneMember zm = zmMapper.selectOne(new LambdaQueryWrapper<GdForumZoneMember>()
                .eq(GdForumZoneMember::getZoneId, z.getId()).eq(GdForumZoneMember::getMemberId, uid));
        if (Integer.valueOf(1).equals(z.getNeedJoinPost()) && (zm == null || !Integer.valueOf(1).equals(zm.getJoinStatus()))) {
            throw new BizException("请先加入「" + z.getName() + "」专区后再" + (isPost ? "发帖" : "回复"));
        }
        if (zm != null && zm.getMuteUntil() != null && zm.getMuteUntil().isAfter(LocalDateTime.now())) {
            throw new BizException(403, "您在该专区处于禁言期（至 " + zm.getMuteUntil().toString().replace('T', ' ').substring(0, 16) + "）");
        }
        return zm;
    }

    private GdForumZoneMember assertZoneMod(Long zoneId, Long uid) {
        GdForumZoneMember zm = zmMapper.selectOne(new LambdaQueryWrapper<GdForumZoneMember>()
                .eq(GdForumZoneMember::getZoneId, zoneId).eq(GdForumZoneMember::getMemberId, uid)
                .eq(GdForumZoneMember::getJoinStatus, 1));
        if (zm == null || nz(zm.getRole()) < 1) throw new BizException(403, "您不是该专区的管理员（版主），无权执行此操作");
        return zm;
    }

    private void decZonePostCount(Long zoneId) {
        zoneMapper.update(null, new LambdaUpdateWrapper<GdForumZone>()
                .eq(GdForumZone::getId, zoneId).setSql("post_count = GREATEST(0, IFNULL(post_count,0) - 1)"));
    }

    private void writeLog(Long zoneId, Long opId, String opType, String action, String targetType, Long targetId, String reason) {
        GdForumModLog l = new GdForumModLog();
        l.setZoneId(zoneId == null ? 0L : zoneId);
        l.setOperatorId(opId == null ? 0L : opId);
        l.setOperatorType(opType); l.setAction(action);
        l.setTargetType(targetType); l.setTargetId(targetId);
        l.setReason(reason == null ? "" : cut(reason, 280));
        modLogMapper.insert(l);
    }

    public void fillPosts(List<GdForumPost> list, Long uid) {
        if (list == null || list.isEmpty()) return;
        Set<Long> zids = list.stream().map(GdForumPost::getZoneId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> mids = list.stream().map(GdForumPost::getMemberId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> zm = zids.isEmpty() ? Map.of() : zoneMapper.selectBatchIds(zids).stream()
                .collect(Collectors.toMap(GdForumZone::getId, GdForumZone::getName, (a, b) -> a));
        Map<Long, GdMember> mm = mids.isEmpty() ? Map.of() : memberMapper.selectBatchIds(mids).stream()
                .collect(Collectors.toMap(GdMember::getId, x -> x, (a, b) -> a));
        Map<String, Integer> roleMap = new HashMap<>();
        if (!zids.isEmpty() && !mids.isEmpty()) {
            zmMapper.selectList(new LambdaQueryWrapper<GdForumZoneMember>()
                            .in(GdForumZoneMember::getZoneId, zids).in(GdForumZoneMember::getMemberId, mids)
                            .ge(GdForumZoneMember::getRole, 1))
                    .forEach(x -> roleMap.put(x.getZoneId() + ":" + x.getMemberId(), nz(x.getRole())));
        }
        Set<Long> likedIds = new HashSet<>(), favedIds = new HashSet<>();
        if (uid != null) {
            Set<Long> pids = list.stream().map(GdForumPost::getId).collect(Collectors.toSet());
            reactMapper.selectList(new LambdaQueryWrapper<GdForumReact>()
                            .eq(GdForumReact::getMemberId, uid).eq(GdForumReact::getTargetType, 1)
                            .in(GdForumReact::getTargetId, pids))
                    .forEach(r -> { if (Integer.valueOf(1).equals(r.getReactType())) likedIds.add(r.getTargetId()); else favedIds.add(r.getTargetId()); });
        }
        for (GdForumPost p : list) {
            p.setZoneName(zm.getOrDefault(p.getZoneId(), ""));
            GdMember m = mm.get(p.getMemberId());
            if (m != null) { p.setAuthorName(m.getNickname()); p.setAuthorAvatar(m.getAvatar()); p.setAuthorRank(m.getRankLevel()); }
            p.setAuthorZoneRole(roleMap.getOrDefault(p.getZoneId() + ":" + p.getMemberId(), 0));
            p.setLiked(likedIds.contains(p.getId()));
            p.setFaved(favedIds.contains(p.getId()));
        }
    }

    private void fillComments(List<GdForumComment> list, Long zoneId, Long uid) {
        if (list == null || list.isEmpty()) return;
        Set<Long> mids = new HashSet<>();
        list.forEach(c -> { mids.add(c.getMemberId()); if (c.getReplyToMemberId() != null) mids.add(c.getReplyToMemberId()); });
        Map<Long, GdMember> mm = memberMapper.selectBatchIds(mids).stream().collect(Collectors.toMap(GdMember::getId, x -> x, (a, b) -> a));
        Map<Long, Integer> roles = zmMapper.selectList(new LambdaQueryWrapper<GdForumZoneMember>()
                        .eq(GdForumZoneMember::getZoneId, zoneId).in(GdForumZoneMember::getMemberId, mids).ge(GdForumZoneMember::getRole, 1))
                .stream().collect(Collectors.toMap(GdForumZoneMember::getMemberId, x -> nz(x.getRole()), (a, b) -> a));
        Set<Long> likedIds = new HashSet<>();
        if (uid != null) {
            Set<Long> cids = list.stream().map(GdForumComment::getId).collect(Collectors.toSet());
            reactMapper.selectList(new LambdaQueryWrapper<GdForumReact>()
                            .eq(GdForumReact::getMemberId, uid).eq(GdForumReact::getTargetType, 2)
                            .eq(GdForumReact::getReactType, 1).in(GdForumReact::getTargetId, cids))
                    .forEach(r -> likedIds.add(r.getTargetId()));
        }
        for (GdForumComment c : list) {
            GdMember m = mm.get(c.getMemberId());
            if (m != null) { c.setAuthorName(m.getNickname()); c.setAuthorAvatar(m.getAvatar()); c.setAuthorRank(m.getRankLevel()); }
            if (c.getReplyToMemberId() != null) {
                GdMember rm = mm.get(c.getReplyToMemberId());
                if (rm != null) c.setReplyToName(rm.getNickname());
            }
            c.setAuthorZoneRole(roles.getOrDefault(c.getMemberId(), 0));
            c.setLiked(likedIds.contains(c.getId()));
        }
    }

    private void fillZoneMembers(List<GdForumZoneMember> list) {
        if (list.isEmpty()) return;
        Set<Long> mids = list.stream().map(GdForumZoneMember::getMemberId).collect(Collectors.toSet());
        Map<Long, GdMember> mm = memberMapper.selectBatchIds(mids).stream().collect(Collectors.toMap(GdMember::getId, x -> x, (a, b) -> a));
        for (GdForumZoneMember x : list) {
            GdMember m = mm.get(x.getMemberId());
            if (m != null) { x.setMemberName(m.getNickname()); x.setAvatar(m.getAvatar()); x.setRankLevel(m.getRankLevel()); }
        }
    }

    private static int nz(Integer v) { return v == null ? 0 : v; }
    private static String cut(String s, int n) { return s == null ? "" : (s.length() <= n ? s : s.substring(0, n) + "…"); }
}
