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

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * v3.1 社交与 IM 核心服务：
 * 1. 双向好友（搜索、申请、同意/拒绝、备注/星标、拉黑屏蔽、删除）
 * 2. 陌生人私信防骚扰（对方回复前限发 3 条纯文字消息，独立折叠，隐私位 16 可关闭）
 * 3. 1v1 私聊与多人群聊（单调递增 msg_seq、client_msg_id 幂等去重、增量拉取、已读清零、2 分钟内撤回、业务卡片、敏感词过滤）
 * 4. 4 类群组（自建群/约局群/俱乐部群/赛事群）与群治理（公告/邀请码入群/群主与管理员/全员禁言/单人禁言/踢人/退群/解散）
 */
@Service
@RequiredArgsConstructor
public class ImService {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RND = new SecureRandom();

    private final GdFriendApplyMapper applyMapper;
    private final GdFriendMapper friendMapper;
    private final GdImConvMapper convMapper;
    private final GdImConvMemberMapper cmMapper;
    private final GdImGroupMapper groupMapper;
    private final GdImMsgMapper msgMapper;
    private final GdMemberMapper memberMapper;
    private final ComplianceService complianceService;
    private final NotifyService notifyService;
    private final ConfigService configService;

    // ==================== 1. 好友与拉黑 ====================

    public List<Map<String, Object>> searchUsers(Long uid, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return List.of();
        String k = keyword.trim();
        List<GdMember> list = memberMapper.selectList(new LambdaQueryWrapper<GdMember>()
                .ne(GdMember::getId, uid)
                .and(w -> w.like(GdMember::getNickname, k).or().eq(GdMember::getPhone, k))
                .last("limit 20"));
        if (list.isEmpty()) return List.of();
        Set<Long> myFriends = friendMapper.selectList(new LambdaQueryWrapper<GdFriend>()
                        .eq(GdFriend::getMemberId, uid).eq(GdFriend::getIsBlocked, 0))
                .stream().map(GdFriend::getFriendId).collect(Collectors.toSet());
        List<Map<String, Object>> out = new ArrayList<>();
        for (GdMember m : list) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", m.getId());
            r.put("nickname", m.getNickname());
            r.put("avatar", m.getAvatar());
            r.put("rankLevel", m.getRankLevel() == null ? 1 : m.getRankLevel());
            r.put("city", PrivacyService.hidden(m.getPrivacyFlags(), PrivacyService.BASIC) ? "" : (m.getCity() == null ? "" : m.getCity()));
            r.put("isFriend", myFriends.contains(m.getId()));
            out.add(r);
        }
        return out;
    }

    public List<GdFriend> listFriends(Long uid, boolean includeBlocked) {
        LambdaQueryWrapper<GdFriend> qw = new LambdaQueryWrapper<GdFriend>().eq(GdFriend::getMemberId, uid);
        if (!includeBlocked) qw.eq(GdFriend::getIsBlocked, 0);
        qw.orderByDesc(GdFriend::getIsStar).orderByAsc(GdFriend::getId);
        List<GdFriend> list = friendMapper.selectList(qw);
        if (!list.isEmpty()) {
            Set<Long> fids = list.stream().map(GdFriend::getFriendId).collect(Collectors.toSet());
            Map<Long, GdMember> mm = memberMapper.selectBatchIds(fids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
            for (GdFriend f : list) {
                GdMember m = mm.get(f.getFriendId());
                if (m != null) { f.setNickname(m.getNickname()); f.setAvatar(m.getAvatar()); f.setRankLevel(m.getRankLevel()); f.setCity(m.getCity()); }
            }
        }
        return list;
    }

    public List<GdFriendApply> listApplies(Long uid) {
        List<GdFriendApply> list = applyMapper.selectList(new LambdaQueryWrapper<GdFriendApply>()
                .eq(GdFriendApply::getToMemberId, uid).orderByAsc(GdFriendApply::getStatus).orderByDesc(GdFriendApply::getId).last("limit 30"));
        if (!list.isEmpty()) {
            Set<Long> fids = list.stream().map(GdFriendApply::getFromMemberId).collect(Collectors.toSet());
            Map<Long, GdMember> mm = memberMapper.selectBatchIds(fids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
            for (GdFriendApply a : list) {
                GdMember m = mm.get(a.getFromMemberId());
                if (m != null) { a.setFromName(m.getNickname()); a.setFromAvatar(m.getAvatar()); a.setFromRank(m.getRankLevel()); }
            }
        }
        return list;
    }

    @Transactional(rollbackFor = Exception.class)
    public GdFriendApply sendFriendApply(Long fromId, Long toId, String helloMsg, String source) {
        if (toId == null || fromId.equals(toId)) throw new BizException("不能添加自己为好友");
        if (memberMapper.selectById(toId) == null) throw new BizException("对方用户不存在");
        if (isBlockedBetween(fromId, toId)) throw new BizException("对方或您已开启拉黑屏蔽，无法发送好友申请");
        if (isFriend(fromId, toId)) throw new BizException("你们已经是好友了");
        complianceService.check(helloMsg);

        // 若对方已向我发过待处理申请，直接自动互加好友
        GdFriendApply rev = applyMapper.selectOne(new LambdaQueryWrapper<GdFriendApply>()
                .eq(GdFriendApply::getFromMemberId, toId).eq(GdFriendApply::getToMemberId, fromId).eq(GdFriendApply::getStatus, 0).last("limit 1"));
        if (rev != null) {
            handleFriendApply(fromId, rev.getId(), true);
            return rev;
        }
        GdFriendApply dup = applyMapper.selectOne(new LambdaQueryWrapper<GdFriendApply>()
                .eq(GdFriendApply::getFromMemberId, fromId).eq(GdFriendApply::getToMemberId, toId).eq(GdFriendApply::getStatus, 0).last("limit 1"));
        if (dup != null) throw new BizException("已发送过好友申请，请等待对方确认");

        GdFriendApply a = new GdFriendApply();
        a.setFromMemberId(fromId); a.setToMemberId(toId);
        a.setHelloMsg(helloMsg == null || helloMsg.isBlank() ? "你好，想加你为牌友！" : cut(helloMsg.trim(), 160));
        a.setSource(source == null || source.isBlank() ? "search" : source);
        a.setStatus(0);
        applyMapper.insert(a);
        notifyService.send(toId, NotifyService.TYPE_SOCIAL, "收到新的好友申请", a.getHelloMsg(), a.getId(), false);
        return a;
    }

    @Transactional(rollbackFor = Exception.class)
    public void handleFriendApply(Long uid, Long applyId, boolean accept) {
        GdFriendApply a = applyMapper.selectById(applyId);
        if (a == null || !uid.equals(a.getToMemberId())) throw new BizException(403, "好友申请不存在或无权处理");
        if (!Integer.valueOf(0).equals(a.getStatus())) throw new BizException("该申请已处理");
        applyMapper.update(null, new LambdaUpdateWrapper<GdFriendApply>()
                .eq(GdFriendApply::getId, applyId).set(GdFriendApply::getStatus, accept ? 1 : 2).set(GdFriendApply::getHandleTime, LocalDateTime.now()));
        if (accept) {
            upsertFriend(a.getFromMemberId(), a.getToMemberId());
            upsertFriend(a.getToMemberId(), a.getFromMemberId());
            // 若已有陌生人私信会话，自动升级为好友单聊(conv_type=1)
            String key = c2cKey(a.getFromMemberId(), a.getToMemberId());
            GdImConv conv = convMapper.selectOne(new LambdaQueryWrapper<GdImConv>().eq(GdImConv::getBizKey, key));
            if (conv != null && Integer.valueOf(3).equals(conv.getConvType())) {
                convMapper.update(null, new LambdaUpdateWrapper<GdImConv>().eq(GdImConv::getId, conv.getId()).set(GdImConv::getConvType, 1));
            } else if (conv == null) {
                conv = ensureC2cConv(a.getFromMemberId(), a.getToMemberId(), 1);
            }
            appendSystemMsg(conv.getId(), "你们已成为好友，现在可以畅快私聊约牌啦！");
            notifyService.send(a.getFromMemberId(), NotifyService.TYPE_SOCIAL, "好友申请已通过", "对方已同意你的好友申请，快去打个招呼吧！", conv.getId(), false);
        }
    }

    public void updateFriend(Long uid, Long friendId, String alias, Integer isStar) {
        GdFriend f = friendMapper.selectOne(new LambdaQueryWrapper<GdFriend>().eq(GdFriend::getMemberId, uid).eq(GdFriend::getFriendId, friendId));
        if (f == null) throw new BizException("好友关系不存在");
        LambdaUpdateWrapper<GdFriend> uw = new LambdaUpdateWrapper<GdFriend>().eq(GdFriend::getId, f.getId());
        if (alias != null) uw.set(GdFriend::getAlias, cut(alias.trim(), 40));
        if (isStar != null) uw.set(GdFriend::getIsStar, isStar > 0 ? 1 : 0);
        friendMapper.update(null, uw);
    }

    @Transactional(rollbackFor = Exception.class)
    public void toggleBlock(Long uid, Long targetId, boolean block) {
        if (uid.equals(targetId)) throw new BizException("不能拉黑自己");
        GdFriend f = friendMapper.selectOne(new LambdaQueryWrapper<GdFriend>().eq(GdFriend::getMemberId, uid).eq(GdFriend::getFriendId, targetId));
        if (f == null) {
            if (!block) return;
            f = new GdFriend(); f.setMemberId(uid); f.setFriendId(targetId); f.setAlias(""); f.setIsStar(0); f.setIsBlocked(1);
            friendMapper.insert(f);
        } else {
            friendMapper.update(null, new LambdaUpdateWrapper<GdFriend>().eq(GdFriend::getId, f.getId()).set(GdFriend::getIsBlocked, block ? 1 : 0));
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void removeFriend(Long uid, Long friendId) {
        friendMapper.delete(new LambdaQueryWrapper<GdFriend>().eq(GdFriend::getMemberId, uid).eq(GdFriend::getFriendId, friendId));
        friendMapper.delete(new LambdaQueryWrapper<GdFriend>().eq(GdFriend::getMemberId, friendId).eq(GdFriend::getFriendId, uid));
    }

    public boolean isFriend(Long a, Long b) {
        return friendMapper.selectCount(new LambdaQueryWrapper<GdFriend>()
                .eq(GdFriend::getMemberId, a).eq(GdFriend::getFriendId, b).eq(GdFriend::getIsBlocked, 0)) > 0
                && friendMapper.selectCount(new LambdaQueryWrapper<GdFriend>()
                .eq(GdFriend::getMemberId, b).eq(GdFriend::getFriendId, a).eq(GdFriend::getIsBlocked, 0)) > 0;
    }

    private boolean isBlockedBetween(Long a, Long b) {
        return friendMapper.selectCount(new LambdaQueryWrapper<GdFriend>()
                .eq(GdFriend::getIsBlocked, 1)
                .and(w -> w.eq(GdFriend::getMemberId, a).eq(GdFriend::getFriendId, b)
                        .or().eq(GdFriend::getMemberId, b).eq(GdFriend::getFriendId, a))) > 0;
    }

    private void upsertFriend(Long a, Long b) {
        GdFriend f = friendMapper.selectOne(new LambdaQueryWrapper<GdFriend>().eq(GdFriend::getMemberId, a).eq(GdFriend::getFriendId, b));
        if (f == null) {
            f = new GdFriend(); f.setMemberId(a); f.setFriendId(b); f.setAlias(""); f.setIsStar(0); f.setIsBlocked(0);
            friendMapper.insert(f);
        } else if (Integer.valueOf(1).equals(f.getIsBlocked())) {
            friendMapper.update(null, new LambdaUpdateWrapper<GdFriend>().eq(GdFriend::getId, f.getId()).set(GdFriend::getIsBlocked, 0));
        }
    }

    // ==================== 2. 会话 / 私信 / 私聊 ====================

    /** 打开与某用户的 1v1 会话（好友->单聊 1；非好友->陌生人私信 3） */
    @Transactional(rollbackFor = Exception.class)
    public GdImConv openDirectConv(Long uid, Long targetId) {
        if (targetId == null || uid.equals(targetId)) throw new BizException("不能与自己发起私聊");
        GdMember peer = memberMapper.selectById(targetId);
        if (peer == null) throw new BizException("对方用户不存在");
        if (isBlockedBetween(uid, targetId)) throw new BizException("已被拉黑屏蔽，无法发起对话");
        boolean fr = isFriend(uid, targetId);
        if (!fr && PrivacyService.hidden(peer.getPrivacyFlags(), PrivacyService.STRANGER_DM)) {
            throw new BizException(403, "对方已关闭陌生人私信，请先发送好友申请");
        }
        return ensureC2cConv(uid, targetId, fr ? 1 : 3);
    }

    /** 列出我的全部会话（含未读总数与陌生人私信分组） */
    public Map<String, Object> listConvs(Long uid) {
        List<GdImConvMember> cms = cmMapper.selectList(new LambdaQueryWrapper<GdImConvMember>()
                .eq(GdImConvMember::getMemberId, uid));
        if (cms.isEmpty()) {
            return Map.of("convs", List.of(), "strangers", List.of(), "totalUnread", 0, "strangerUnread", 0);
        }
        Map<Long, GdImConvMember> cmMap = cms.stream().collect(Collectors.toMap(GdImConvMember::getConvId, x -> x, (a, b) -> a));
        List<GdImConv> convs = convMapper.selectList(new LambdaQueryWrapper<GdImConv>()
                .in(GdImConv::getId, cmMap.keySet()).eq(GdImConv::getStatus, 0)
                .orderByDesc(GdImConv::getLastMsgTime, GdImConv::getId));

        // 批量查群与对端会员信息
        Set<Long> grpConvIds = convs.stream().filter(c -> Integer.valueOf(2).equals(c.getConvType())).map(GdImConv::getId).collect(Collectors.toSet());
        Map<Long, GdImGroup> grpMap = grpConvIds.isEmpty() ? Map.of() : groupMapper.selectList(new LambdaQueryWrapper<GdImGroup>()
                .in(GdImGroup::getConvId, grpConvIds)).stream().collect(Collectors.toMap(GdImGroup::getConvId, x -> x, (a, b) -> a));

        Set<Long> peerIds = new HashSet<>();
        Map<Long, Long> convPeer = new HashMap<>();
        for (GdImConv c : convs) {
            if (!Integer.valueOf(2).equals(c.getConvType()) && c.getBizKey() != null && c.getBizKey().startsWith("c2c:")) {
                String[] ps = c.getBizKey().split(":");
                if (ps.length == 3) {
                    long p1 = Long.parseLong(ps[1]), p2 = Long.parseLong(ps[2]);
                    long peer = p1 == uid ? p2 : p1;
                    peerIds.add(peer);
                    convPeer.put(c.getId(), peer);
                }
            }
        }
        Map<Long, GdMember> mm = peerIds.isEmpty() ? Map.of() : memberMapper.selectBatchIds(peerIds).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        Map<Long, String> aliases = peerIds.isEmpty() ? Map.of() : friendMapper.selectList(new LambdaQueryWrapper<GdFriend>()
                        .eq(GdFriend::getMemberId, uid).in(GdFriend::getFriendId, peerIds))
                .stream().filter(f -> f.getAlias() != null && !f.getAlias().isBlank())
                .collect(Collectors.toMap(GdFriend::getFriendId, GdFriend::getAlias, (a, b) -> a));

        List<Map<String, Object>> mainList = new ArrayList<>(), strangerList = new ArrayList<>();
        int totalUnread = 0, strangerUnread = 0;
        for (GdImConv c : convs) {
            GdImConvMember my = cmMap.get(c.getId());
            int unread = nz(my.getUnreadCount());
            totalUnread += unread;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c.getId());
            item.put("convType", c.getConvType());
            item.put("lastMsgSeq", c.getLastMsgSeq());
            item.put("lastMsgPreview", c.getLastMsgPreview());
            item.put("lastMsgTime", c.getLastMsgTime());
            item.put("unread", unread);
            item.put("isPinned", nz(my.getIsPinned()));
            item.put("isMuted", nz(my.getIsMuted()));
            if (Integer.valueOf(2).equals(c.getConvType())) {
                GdImGroup g = grpMap.get(c.getId());
                if (g != null && Integer.valueOf(1).equals(g.getStatus())) continue;
                item.put("title", g != null ? g.getName() : "群聊");
                item.put("groupId", g == null ? null : g.getId());
                item.put("groupType", g == null ? 1 : g.getGroupType());
                item.put("memberCount", g == null ? 0 : g.getMemberCount());
                item.put("avatar", "");
                mainList.add(item);
            } else {
                Long pid = convPeer.get(c.getId());
                GdMember pm = pid == null ? null : mm.get(pid);
                String name = pid != null && aliases.containsKey(pid) ? aliases.get(pid) : (pm != null ? pm.getNickname() : "牌友");
                item.put("peerId", pid);
                item.put("title", name);
                item.put("avatar", pm == null ? "" : (pm.getAvatar() == null ? "" : pm.getAvatar()));
                item.put("rankLevel", pm == null ? 1 : nz(pm.getRankLevel()));
                if (Integer.valueOf(3).equals(c.getConvType())) {
                    strangerUnread += unread;
                    strangerList.add(item);
                } else {
                    mainList.add(item);
                }
            }
        }
        // 置顶优先
        mainList.sort((a, b) -> Integer.compare((int) b.get("isPinned"), (int) a.get("isPinned")));
        return Map.of("convs", mainList, "strangers", strangerList, "totalUnread", totalUnread, "strangerUnread", strangerUnread);
    }

    /** 拉取会话详情与消息（支持 afterSeq 增量轮询 & 首次自动标记已读） */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> roomMessages(Long uid, Long convId, Long afterSeq, boolean markRead) {
        GdImConv conv = convMapper.selectById(convId);
        if (conv == null || !Integer.valueOf(0).equals(conv.getStatus())) throw new BizException("会话不存在");
        GdImConvMember my = assertInConv(convId, uid);

        LambdaQueryWrapper<GdImMsg> qw = new LambdaQueryWrapper<GdImMsg>().eq(GdImMsg::getConvId, convId);
        if (afterSeq != null && afterSeq > 0) {
            qw.gt(GdImMsg::getMsgSeq, afterSeq).orderByAsc(GdImMsg::getMsgSeq).last("limit 100");
        } else {
            qw.orderByDesc(GdImMsg::getMsgSeq).last("limit 60");
        }
        List<GdImMsg> msgs = msgMapper.selectList(qw);
        if (afterSeq == null || afterSeq <= 0) Collections.reverse(msgs);
        fillMsgs(msgs);

        if (markRead && (nz(my.getUnreadCount()) > 0 || (conv.getLastMsgSeq() != null && conv.getLastMsgSeq() > nzl(my.getLastReadSeq())))) {
            cmMapper.update(null, new LambdaUpdateWrapper<GdImConvMember>()
                    .eq(GdImConvMember::getId, my.getId())
                    .set(GdImConvMember::getUnreadCount, 0)
                    .set(GdImConvMember::getLastReadSeq, nzl(conv.getLastMsgSeq())));
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("conv", conv);
        res.put("myRole", nz(my.getRole()));
        res.put("isPinned", nz(my.getIsPinned()));
        res.put("isMuted", nz(my.getIsMuted()));
        res.put("messages", msgs);

        if (Integer.valueOf(2).equals(conv.getConvType())) {
            GdImGroup g = groupMapper.selectOne(new LambdaQueryWrapper<GdImGroup>().eq(GdImGroup::getConvId, convId).last("limit 1"));
            res.put("group", g);
            res.put("title", g != null ? g.getName() : "群聊");
        } else if (conv.getBizKey() != null && conv.getBizKey().startsWith("c2c:")) {
            String[] ps = conv.getBizKey().split(":");
            long peerId = Long.parseLong(ps[1]) == uid ? Long.parseLong(ps[2]) : Long.parseLong(ps[1]);
            GdMember pm = memberMapper.selectById(peerId);
            res.put("peerId", peerId);
            res.put("title", pm != null ? pm.getNickname() : "牌友");
            res.put("isFriend", isFriend(uid, peerId));
            res.put("blocked", isBlockedBetween(uid, peerId));
        }
        return res;
    }

    /** 发送消息（幂等 clientMsgId、敏感词过滤、陌生人 3 条上限、群禁言校验、原子 msg_seq） */
    @Transactional(rollbackFor = Exception.class)
    public GdImMsg sendMsg(Long uid, Long convId, Integer msgType, String content, String extraJson, String clientMsgId, Long replyMsgId) {
        GdImConv conv = convMapper.selectById(convId);
        if (conv == null || !Integer.valueOf(0).equals(conv.getStatus())) throw new BizException("会话不存在或已关闭");
        GdImConvMember my = assertInConv(convId, uid);
        int mt = msgType == null ? 1 : msgType;
        if (content == null || content.trim().isEmpty()) throw new BizException("消息内容不能为空");
        String text = content.trim();
        if (text.length() > 1000) throw new BizException("单条消息请控制在 1000 字以内");
        complianceService.check(text);

        // 幂等去重
        if (clientMsgId != null && !clientMsgId.isBlank()) {
            GdImMsg dup = msgMapper.selectOne(new LambdaQueryWrapper<GdImMsg>()
                    .eq(GdImMsg::getSenderId, uid).eq(GdImMsg::getClientMsgId, clientMsgId.trim()).last("limit 1"));
            if (dup != null) { fillMsgs(List.of(dup)); return dup; }
        }

        if (Integer.valueOf(2).equals(conv.getConvType())) {
            GdImGroup g = groupMapper.selectOne(new LambdaQueryWrapper<GdImGroup>().eq(GdImGroup::getConvId, convId).last("limit 1"));
            if (g == null || Integer.valueOf(1).equals(g.getStatus())) throw new BizException("该群组已解散");
            if (Integer.valueOf(1).equals(g.getMuteAll()) && nz(my.getRole()) < 1) {
                throw new BizException(403, "当前已开启全员禁言，仅群主和管理员可发言");
            }
            if (my.getMuteUntil() != null && my.getMuteUntil().isAfter(LocalDateTime.now())) {
                throw new BizException(403, "您已被管理员禁言");
            }
        } else {
            long peerId = parsePeer(conv.getBizKey(), uid);
            if (isBlockedBetween(uid, peerId)) throw new BizException(403, "消息已发出，但被对方拒收（存在拉黑关系）");
            if (Integer.valueOf(3).equals(conv.getConvType())) {
                // 陌生人私信防骚扰：对方未回复前最多发 N 条纯文字消息
                long peerReplied = msgMapper.selectCount(new LambdaQueryWrapper<GdImMsg>()
                        .eq(GdImMsg::getConvId, convId).eq(GdImMsg::getSenderId, peerId).eq(GdImMsg::getStatus, 0));
                if (peerReplied == 0) {
                    if (mt != 1) throw new BizException("对方回复前，陌生人私信仅支持发送纯文字消息");
                    int maxMsgs = (int) configService.getLong("gd.im.strangerMaxMsgs", 3L);
                    long mySent = msgMapper.selectCount(new LambdaQueryWrapper<GdImMsg>()
                            .eq(GdImMsg::getConvId, convId).eq(GdImMsg::getSenderId, uid));
                    if (mySent >= maxMsgs) {
                        throw new BizException("对方回复前最多发送 " + maxMsgs + " 条打招呼消息，建议先添加好友");
                    }
                }
            }
        }

        // 原子递增会话序号
        convMapper.update(null, new LambdaUpdateWrapper<GdImConv>()
                .eq(GdImConv::getId, convId).setSql("last_msg_seq = IFNULL(last_msg_seq,0) + 1"));
        long seq = nzl(convMapper.selectById(convId).getLastMsgSeq());

        GdImMsg m = new GdImMsg();
        m.setConvId(convId); m.setMsgSeq(seq);
        m.setClientMsgId(clientMsgId == null || clientMsgId.isBlank() ? null : clientMsgId.trim());
        m.setSenderId(uid); m.setMsgType(mt);
        m.setContent(text); m.setExtraJson(extraJson);
        m.setReplyMsgId(replyMsgId); m.setStatus(0);
        msgMapper.insert(m);

        GdMember sender = memberMapper.selectById(uid);
        String preview = (Integer.valueOf(2).equals(conv.getConvType()) && sender != null ? sender.getNickname() + "：" : "")
                + (mt == 4 ? "[分享卡片] " + text : text);
        convMapper.update(null, new LambdaUpdateWrapper<GdImConv>()
                .eq(GdImConv::getId, convId)
                .set(GdImConv::getLastMsgPreview, cut(preview, 120))
                .set(GdImConv::getLastMsgTime, LocalDateTime.now()));
        cmMapper.update(null, new LambdaUpdateWrapper<GdImConvMember>()
                .eq(GdImConvMember::getConvId, convId).ne(GdImConvMember::getMemberId, uid)
                .setSql("unread_count = IFNULL(unread_count,0) + 1"));
        cmMapper.update(null, new LambdaUpdateWrapper<GdImConvMember>()
                .eq(GdImConvMember::getId, my.getId()).set(GdImConvMember::getLastReadSeq, seq).set(GdImConvMember::getUnreadCount, 0));

        fillMsgs(List.of(m));
        return m;
    }

    /** 2 分钟内撤回自己发送的消息 */
    @Transactional(rollbackFor = Exception.class)
    public void recallMsg(Long uid, Long msgId) {
        GdImMsg m = msgMapper.selectById(msgId);
        if (m == null || !Integer.valueOf(0).equals(m.getStatus())) throw new BizException("消息不存在或已撤回");
        if (!uid.equals(m.getSenderId())) throw new BizException(403, "只能撤回自己发送的消息");
        long win = configService.getLong("gd.im.recallSeconds", 120L);
        if (m.getCreateTime() != null && Duration.between(m.getCreateTime(), LocalDateTime.now()).getSeconds() > win) {
            throw new BizException("发送超过 " + (win / 60) + " 分钟，无法撤回");
        }
        msgMapper.update(null, new LambdaUpdateWrapper<GdImMsg>()
                .eq(GdImMsg::getId, msgId).set(GdImMsg::getStatus, 1).set(GdImMsg::getContent, "对方撤回了一条消息"));
    }

    public void setConvPref(Long uid, Long convId, Integer pinned, Integer muted) {
        GdImConvMember my = assertInConv(convId, uid);
        LambdaUpdateWrapper<GdImConvMember> uw = new LambdaUpdateWrapper<GdImConvMember>().eq(GdImConvMember::getId, my.getId());
        if (pinned != null) uw.set(GdImConvMember::getIsPinned, pinned > 0 ? 1 : 0);
        if (muted != null) uw.set(GdImConvMember::getIsMuted, muted > 0 ? 1 : 0);
        cmMapper.update(null, uw);
    }

    // ==================== 3. 多人群组与群治理 ====================

    public List<GdImGroup> listGroups(Long uid, boolean onlyMine) {
        Set<Long> myConvIds = cmMapper.selectList(new LambdaQueryWrapper<GdImConvMember>().eq(GdImConvMember::getMemberId, uid))
                .stream().map(GdImConvMember::getConvId).collect(Collectors.toSet());
        Map<Long, Integer> roleMap = cmMapper.selectList(new LambdaQueryWrapper<GdImConvMember>().eq(GdImConvMember::getMemberId, uid))
                .stream().collect(Collectors.toMap(GdImConvMember::getConvId, x -> nz(x.getRole()), (a, b) -> a));
        LambdaQueryWrapper<GdImGroup> qw = new LambdaQueryWrapper<GdImGroup>().eq(GdImGroup::getStatus, 0);
        if (onlyMine) {
            if (myConvIds.isEmpty()) return List.of();
            qw.in(GdImGroup::getConvId, myConvIds);
        } else {
            qw.eq(GdImGroup::getJoinMode, 0);
        }
        qw.orderByDesc(GdImGroup::getMemberCount, GdImGroup::getId);
        List<GdImGroup> list = groupMapper.selectList(qw);
        for (GdImGroup g : list) {
            g.setJoined(myConvIds.contains(g.getConvId()));
            g.setMyRole(roleMap.getOrDefault(g.getConvId(), 0));
        }
        return list;
    }

    @Transactional(rollbackFor = Exception.class)
    public GdImGroup createGroup(Long uid, String name, Integer groupType, Long refId, String notice, List<Long> memberIds) {
        if (name == null || name.trim().length() < 2) throw new BizException("群名称至少 2 个字");
        complianceService.check(name, notice);
        int gt = groupType == null || groupType < 1 || groupType > 4 ? 1 : groupType;
        int maxM = (int) configService.getLong("gd.im.groupMaxMembers", 200L);

        GdImGroup g = new GdImGroup();
        g.setName(cut(name.trim(), 40)); g.setGroupType(gt); g.setRefId(refId);
        g.setOwnerId(uid); g.setNotice(notice == null ? "" : cut(notice.trim(), 300));
        g.setJoinMode(0); g.setMaxMembers(maxM); g.setMemberCount(1); g.setMuteAll(0);
        g.setInviteCode(genCode()); g.setStatus(0);
        groupMapper.insert(g);

        GdImConv c = new GdImConv();
        c.setConvType(2); c.setBizKey("grp:" + g.getId());
        c.setLastMsgSeq(0L); c.setLastMsgPreview("群组已创建"); c.setLastMsgTime(LocalDateTime.now()); c.setStatus(0);
        convMapper.insert(c);
        groupMapper.update(null, new LambdaUpdateWrapper<GdImGroup>().eq(GdImGroup::getId, g.getId()).set(GdImGroup::getConvId, c.getId()));
        g.setConvId(c.getId());

        addConvMember(c.getId(), uid, 2);
        int count = 1;
        if (memberIds != null) {
            for (Long mid : new LinkedHashSet<>(memberIds)) {
                if (mid != null && !mid.equals(uid) && memberMapper.selectById(mid) != null) {
                    addConvMember(c.getId(), mid, 0);
                    count++;
                }
            }
        }
        if (count > 1) {
            groupMapper.update(null, new LambdaUpdateWrapper<GdImGroup>().eq(GdImGroup::getId, g.getId()).set(GdImGroup::getMemberCount, count));
            g.setMemberCount(count);
        }
        appendSystemMsg(c.getId(), "欢迎加入「" + g.getName() + "」！请文明交流，严禁涉赌与广告。");
        return g;
    }

    @Transactional(rollbackFor = Exception.class)
    public GdImGroup joinGroup(Long uid, Long groupId, String inviteCode) {
        GdImGroup g = groupId != null ? groupMapper.selectById(groupId)
                : groupMapper.selectOne(new LambdaQueryWrapper<GdImGroup>().eq(GdImGroup::getInviteCode, inviteCode == null ? "" : inviteCode.trim().toUpperCase()));
        if (g == null || Integer.valueOf(1).equals(g.getStatus())) throw new BizException("群组不存在或已解散");
        if (groupId != null && Integer.valueOf(1).equals(g.getJoinMode()) && (inviteCode == null || !inviteCode.trim().equalsIgnoreCase(g.getInviteCode()))) {
            throw new BizException(403, "该群需通过邀请码加入");
        }
        boolean already = cmMapper.selectCount(new LambdaQueryWrapper<GdImConvMember>()
                .eq(GdImConvMember::getConvId, g.getConvId()).eq(GdImConvMember::getMemberId, uid)) > 0;
        if (already) return g;
        if (nz(g.getMemberCount()) >= nz(g.getMaxMembers())) throw new BizException("该群人数已满");
        addConvMember(g.getConvId(), uid, 0);
        groupMapper.update(null, new LambdaUpdateWrapper<GdImGroup>()
                .eq(GdImGroup::getId, g.getId()).setSql("member_count = IFNULL(member_count,0) + 1"));
        GdMember m = memberMapper.selectById(uid);
        appendSystemMsg(g.getConvId(), (m != null ? m.getNickname() : "新牌友") + " 加入了群聊");
        return groupMapper.selectById(g.getId());
    }

    public Map<String, Object> groupDetail(Long uid, Long groupId) {
        GdImGroup g = groupMapper.selectById(groupId);
        if (g == null) throw new BizException("群组不存在");
        List<GdImConvMember> members = cmMapper.selectList(new LambdaQueryWrapper<GdImConvMember>()
                .eq(GdImConvMember::getConvId, g.getConvId()).orderByDesc(GdImConvMember::getRole).orderByAsc(GdImConvMember::getId));
        if (!members.isEmpty()) {
            Map<Long, GdMember> mm = memberMapper.selectBatchIds(members.stream().map(GdImConvMember::getMemberId).collect(Collectors.toSet()))
                    .stream().collect(Collectors.toMap(GdMember::getId, x -> x));
            for (GdImConvMember cm : members) {
                GdMember m = mm.get(cm.getMemberId());
                if (m != null) { cm.setNickname(m.getNickname()); cm.setAvatar(m.getAvatar()); cm.setRankLevel(m.getRankLevel()); }
            }
        }
        GdImConvMember my = members.stream().filter(x -> uid.equals(x.getMemberId())).findFirst().orElse(null);
        return Map.of("group", g, "members", members, "myRole", my == null ? -1 : nz(my.getRole()));
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateGroup(Long uid, Long groupId, String name, String notice, Integer muteAll, Integer joinMode) {
        GdImGroup g = groupMapper.selectById(groupId);
        if (g == null || Integer.valueOf(1).equals(g.getStatus())) throw new BizException("群组不存在");
        GdImConvMember my = assertInConv(g.getConvId(), uid);
        if (nz(my.getRole()) < 1) throw new BizException(403, "仅群主或管理员可修改群设置");
        complianceService.check(name, notice);
        LambdaUpdateWrapper<GdImGroup> uw = new LambdaUpdateWrapper<GdImGroup>().eq(GdImGroup::getId, groupId);
        if (name != null && !name.isBlank()) uw.set(GdImGroup::getName, cut(name.trim(), 40));
        if (notice != null) uw.set(GdImGroup::getNotice, cut(notice.trim(), 300));
        if (muteAll != null) uw.set(GdImGroup::getMuteAll, muteAll > 0 ? 1 : 0);
        if (joinMode != null) uw.set(GdImGroup::getJoinMode, joinMode > 0 ? 1 : 0);
        groupMapper.update(null, uw);
    }

    @Transactional(rollbackFor = Exception.class)
    public void groupMemberAction(Long uid, Long groupId, Long targetId, String action, Integer muteHours) {
        GdImGroup g = groupMapper.selectById(groupId);
        if (g == null || Integer.valueOf(1).equals(g.getStatus())) throw new BizException("群组不存在");
        GdImConvMember my = assertInConv(g.getConvId(), uid);
        GdImConvMember tgt = assertInConv(g.getConvId(), targetId);
        if (uid.equals(targetId)) throw new BizException("不能对自己执行该操作");
        String act = action == null ? "" : action.trim().toUpperCase();
        if ("SET_ADMIN".equals(act) || "UNSET_ADMIN".equals(act)) {
            if (nz(my.getRole()) < 2) throw new BizException(403, "仅群主可任免管理员");
            cmMapper.update(null, new LambdaUpdateWrapper<GdImConvMember>()
                    .eq(GdImConvMember::getId, tgt.getId()).set(GdImConvMember::getRole, "SET_ADMIN".equals(act) ? 1 : 0));
        } else if ("KICK".equals(act)) {
            if (nz(my.getRole()) <= nz(tgt.getRole())) throw new BizException(403, "权限不足");
            cmMapper.deleteById(tgt.getId());
            groupMapper.update(null, new LambdaUpdateWrapper<GdImGroup>()
                    .eq(GdImGroup::getId, groupId).setSql("member_count = GREATEST(0, IFNULL(member_count,0) - 1)"));
        } else if ("MUTE".equals(act)) {
            if (nz(my.getRole()) <= nz(tgt.getRole())) throw new BizException(403, "权限不足");
            int hrs = muteHours == null ? 24 : muteHours;
            cmMapper.update(null, new LambdaUpdateWrapper<GdImConvMember>()
                    .eq(GdImConvMember::getId, tgt.getId())
                    .set(GdImConvMember::getMuteUntil, hrs > 0 ? LocalDateTime.now().plusHours(hrs) : null));
        } else {
            throw new BizException("未知操作");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void quitOrDismissGroup(Long uid, Long groupId) {
        GdImGroup g = groupMapper.selectById(groupId);
        if (g == null || Integer.valueOf(1).equals(g.getStatus())) return;
        GdImConvMember my = assertInConv(g.getConvId(), uid);
        if (nz(my.getRole()) >= 2) {
            groupMapper.update(null, new LambdaUpdateWrapper<GdImGroup>().eq(GdImGroup::getId, groupId).set(GdImGroup::getStatus, 1));
            convMapper.update(null, new LambdaUpdateWrapper<GdImConv>().eq(GdImConv::getId, g.getConvId()).set(GdImConv::getStatus, 1));
        } else {
            cmMapper.deleteById(my.getId());
            groupMapper.update(null, new LambdaUpdateWrapper<GdImGroup>()
                    .eq(GdImGroup::getId, groupId).setSql("member_count = GREATEST(0, IFNULL(member_count,0) - 1)"));
        }
    }

    /** 汇总当前会员未读 IM 消息数 */
    public int totalUnread(Long uid) {
        return cmMapper.selectList(new LambdaQueryWrapper<GdImConvMember>().eq(GdImConvMember::getMemberId, uid))
                .stream().mapToInt(x -> nz(x.getUnreadCount())).sum();
    }

    public long pendingApplies(Long uid) {
        return applyMapper.selectCount(new LambdaQueryWrapper<GdFriendApply>()
                .eq(GdFriendApply::getToMemberId, uid).eq(GdFriendApply::getStatus, 0));
    }

    // ==================== 辅助方法 ====================

    private GdImConv ensureC2cConv(Long a, Long b, int type) {
        String key = c2cKey(a, b);
        GdImConv c = convMapper.selectOne(new LambdaQueryWrapper<GdImConv>().eq(GdImConv::getBizKey, key));
        if (c == null) {
            c = new GdImConv();
            c.setConvType(type); c.setBizKey(key); c.setLastMsgSeq(0L);
            c.setLastMsgPreview(""); c.setLastMsgTime(LocalDateTime.now()); c.setStatus(0);
            convMapper.insert(c);
            addConvMember(c.getId(), a, 0);
            addConvMember(c.getId(), b, 0);
        } else if (type == 1 && Integer.valueOf(3).equals(c.getConvType())) {
            convMapper.update(null, new LambdaUpdateWrapper<GdImConv>().eq(GdImConv::getId, c.getId()).set(GdImConv::getConvType, 1));
            c.setConvType(1);
        }
        return c;
    }

    private void addConvMember(Long convId, Long memberId, int role) {
        GdImConvMember cm = new GdImConvMember();
        cm.setConvId(convId); cm.setMemberId(memberId); cm.setRole(role);
        cm.setLastReadSeq(0L); cm.setUnreadCount(0); cm.setIsPinned(0); cm.setIsMuted(0); cm.setJoinTime(LocalDateTime.now());
        cmMapper.insert(cm);
    }

    private void appendSystemMsg(Long convId, String text) {
        convMapper.update(null, new LambdaUpdateWrapper<GdImConv>().eq(GdImConv::getId, convId).setSql("last_msg_seq = IFNULL(last_msg_seq,0) + 1"));
        long seq = nzl(convMapper.selectById(convId).getLastMsgSeq());
        GdImMsg m = new GdImMsg();
        m.setConvId(convId); m.setMsgSeq(seq); m.setSenderId(0L); m.setMsgType(5); m.setContent(text); m.setStatus(0);
        msgMapper.insert(m);
        convMapper.update(null, new LambdaUpdateWrapper<GdImConv>().eq(GdImConv::getId, convId)
                .set(GdImConv::getLastMsgPreview, cut("系统：" + text, 120)).set(GdImConv::getLastMsgTime, LocalDateTime.now()));
    }

    private GdImConvMember assertInConv(Long convId, Long uid) {
        GdImConvMember cm = cmMapper.selectOne(new LambdaQueryWrapper<GdImConvMember>()
                .eq(GdImConvMember::getConvId, convId).eq(GdImConvMember::getMemberId, uid));
        if (cm == null) throw new BizException(403, "您不是该会话成员");
        return cm;
    }

    private void fillMsgs(List<GdImMsg> list) {
        if (list == null || list.isEmpty()) return;
        Set<Long> sids = list.stream().map(GdImMsg::getSenderId).filter(id -> id != null && id > 0).collect(Collectors.toSet());
        Map<Long, GdMember> mm = sids.isEmpty() ? Map.of() : memberMapper.selectBatchIds(sids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        for (GdImMsg m : list) {
            if (m.getSenderId() == null || m.getSenderId() == 0L) {
                m.setSenderName("系统");
            } else {
                GdMember gm = mm.get(m.getSenderId());
                if (gm != null) { m.setSenderName(gm.getNickname()); m.setSenderAvatar(gm.getAvatar()); m.setSenderRank(gm.getRankLevel()); }
            }
        }
    }

    private String genCode() {
        for (int t = 0; t < 10; t++) {
            StringBuilder sb = new StringBuilder("SC");
            for (int i = 0; i < 6; i++) sb.append(CODE_CHARS.charAt(RND.nextInt(CODE_CHARS.length())));
            String code = sb.toString();
            if (groupMapper.selectCount(new LambdaQueryWrapper<GdImGroup>().eq(GdImGroup::getInviteCode, code)) == 0) return code;
        }
        return "SC" + (System.currentTimeMillis() % 1000000);
    }

    private static String c2cKey(Long a, Long b) { return "c2c:" + Math.min(a, b) + ":" + Math.max(a, b); }
    private static long parsePeer(String key, Long uid) {
        String[] ps = key.split(":");
        long p1 = Long.parseLong(ps[1]), p2 = Long.parseLong(ps[2]);
        return p1 == uid ? p2 : p1;
    }
    private static int nz(Integer v) { return v == null ? 0 : v; }
    private static long nzl(Long v) { return v == null ? 0L : v; }
    private static String cut(String s, int n) { return s == null ? "" : (s.length() <= n ? s : s.substring(0, n) + "…"); }
}
