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

/** 核销记录 */
@RestController
@RequestMapping("/api/admin/gd/verifyRecord")
@RequiredArgsConstructor
public class VerifyRecordController extends BaseCrudController<GdVerifyRecordService, GdVerifyRecord> {
    @Override public String permPrefix() { return "gd:verifyRecord"; }
    @Override public String moduleName() { return "核销记录"; }
    private final NameHelper nameHelper;
    private final GdMemberCardService cardService;
    private final GdMemberCouponService couponService;

    @Override
    protected void fill(List<GdVerifyRecord> list) {
        nameHelper.members(list, GdVerifyRecord::getMemberId, GdVerifyRecord::setMemberName);
        nameHelper.bases(list, GdVerifyRecord::getBaseId, GdVerifyRecord::setBaseName);
        Set<Long> cids = new HashSet<>(), qids = new HashSet<>();
        list.forEach(x -> { if (x.getMemberCardId() != null) cids.add(x.getMemberCardId()); if (x.getCouponId() != null) qids.add(x.getCouponId()); });
        Map<Long, String> cn = new HashMap<>(), qn = new HashMap<>();
        if (!cids.isEmpty()) cardService.listByIds(cids).forEach(c -> cn.put(c.getId(), c.getCardName() + "(" + c.getCardNo() + ")"));
        if (!qids.isEmpty()) couponService.listByIds(qids).forEach(c -> qn.put(c.getId(), c.getCouponName()));
        list.forEach(x -> x.setItemName(x.getMemberCardId() != null ? cn.get(x.getMemberCardId()) : qn.get(x.getCouponId())));
    }

    @Override
    protected void beforeSave(GdVerifyRecord r, boolean isAdd) { throw new BizException("核销记录由核销操作自动生成，不支持手工新增或修改"); }
}
