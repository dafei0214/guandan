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

/** 邀请记录 */
@RestController
@RequestMapping("/api/admin/gd/inviteRecord")
@RequiredArgsConstructor
public class InviteRecordController extends BaseCrudController<GdInviteRecordService, GdInviteRecord> {
    @Override public String permPrefix() { return "gd:inviteRecord"; }
    @Override public String moduleName() { return "邀请记录"; }
    private final NameHelper nameHelper;
    @Override
    protected void fill(List<GdInviteRecord> list) {
        nameHelper.members(list, GdInviteRecord::getInviterId, GdInviteRecord::setInviterName);
        nameHelper.members(list, GdInviteRecord::getInviteeId, GdInviteRecord::setInviteeName);
    }
}
