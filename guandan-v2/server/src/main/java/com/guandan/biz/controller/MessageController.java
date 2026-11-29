package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 消息通知 */
@RestController
@RequestMapping("/api/admin/gd/message")
@RequiredArgsConstructor
public class MessageController extends BaseCrudController<GdMessageService, GdMessage> {
    @Override public String permPrefix() { return "gd:message"; }
    @Override public String moduleName() { return "消息通知"; }
    private final NameHelper nameHelper;
    private final NotifyService notifyService;
    private final GdMemberService memberService;

    @Data
    public static class Broadcast { private String title; private String content; private List<Long> memberIds; private boolean subscribe; }

    @Override
    protected void fill(List<GdMessage> list) { nameHelper.members(list, GdMessage::getMemberId, GdMessage::setMemberName); }

    /** 发送系统通知（指定会员或全部会员） */
    @PostMapping("/broadcast")
    @Perm("@:add")
    @Log(title = "消息通知", type = Log.BizType.INSERT)
    public R<Void> broadcast(@RequestBody Broadcast b) {
        if (b.getTitle() == null || b.getContent() == null) throw new BizException("请填写标题和内容");
        List<Long> ids = b.getMemberIds() == null || b.getMemberIds().isEmpty()
                ? memberService.list(new LambdaQueryWrapper<GdMember>().select(GdMember::getId).eq(GdMember::getStatus, 0)).stream().map(GdMember::getId).toList()
                : b.getMemberIds();
        ids.forEach(id -> notifyService.send(id, NotifyService.TYPE_SYSTEM, b.getTitle(), b.getContent(), null, b.isSubscribe()));
        return R.okMsg("已发送给 " + ids.size() + " 位会员");
    }
}
