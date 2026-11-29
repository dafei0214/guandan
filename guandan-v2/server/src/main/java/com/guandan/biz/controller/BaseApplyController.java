package com.guandan.biz.controller;

import com.guandan.biz.entity.GdBase;
import com.guandan.biz.entity.GdBaseApply;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/** 基地入驻申请审核 */
@RestController
@RequestMapping("/api/admin/gd/baseApply")
@RequiredArgsConstructor
public class BaseApplyController extends BaseCrudController<GdBaseApplyService, GdBaseApply> {
    private final NameHelper nameHelper;
    private final GdBaseService baseService;
    private final NotifyService notifyService;

    @Override public String permPrefix() { return "gd:baseApply"; }
    @Override public String moduleName() { return "入驻申请"; }

    @Override
    protected void fill(List<GdBaseApply> list) { nameHelper.members(list, GdBaseApply::getMemberId, GdBaseApply::setMemberName); }

    @Override
    protected void beforeSave(GdBaseApply a, boolean isAdd) { if (isAdd && a.getStatus() == null) a.setStatus(0); }

    @PutMapping("/audit")
    @Perm("@:audit")
    @Log(title = "入驻审核", type = Log.BizType.AUDIT)
    @Transactional(rollbackFor = Exception.class)
    public R<Void> audit(@RequestBody GdBaseApply body) {
        GdBaseApply a = service.getById(body.getId());
        if (a == null) throw new BizException("申请不存在");
        if (a.getStatus() != 0) throw new BizException("该申请已审核");
        if (body.getStatus() == null || (body.getStatus() != 1 && body.getStatus() != 2)) throw new BizException("请选择审核结果");
        if (body.getStatus() == 2 && (body.getAuditRemark() == null || body.getAuditRemark().isBlank())) throw new BizException("驳回时请填写审核意见");
        a.setStatus(body.getStatus());
        a.setAuditRemark(body.getAuditRemark());
        a.setAuditBy(SecurityUtils.get().getNickname());
        a.setAuditTime(LocalDateTime.now());
        if (body.getStatus() == 1) {
            GdBase b = new GdBase();
            b.setName(a.getBaseName());
            b.setContact(a.getContact());
            b.setPhone(a.getPhone());
            b.setCity(a.getCity());
            b.setAddress(a.getAddress());
            b.setLongitude(a.getLongitude());
            b.setLatitude(a.getLatitude());
            b.setTableCount(a.getTableCount());
            b.setBusinessHours(a.getBusinessHours());
            b.setIntro(a.getIntro());
            String photos = a.getPhotos();
            b.setImages(photos);
            b.setCover(photos == null || photos.isBlank() ? null : photos.split(",")[0]);
            b.setOwnerId(a.getMemberId());
            b.setStatus(0);
            b.setRecommend(0);
            b.setSource(1);
            b.setSort(99);
            baseService.save(b);
            a.setBaseId(b.getId());
        }
        service.updateById(a);
        notifyService.send(a.getMemberId(), NotifyService.TYPE_AUDIT, "基地入驻审核" + (body.getStatus() == 1 ? "通过" : "未通过"),
                body.getStatus() == 1 ? "恭喜！【" + a.getBaseName() + "】已通过审核并上线，您可在“我的-基地核销”中为会员核销。"
                        : "【" + a.getBaseName() + "】未通过审核，原因：" + a.getAuditRemark(), a.getId(), true);
        return R.okMsg(body.getStatus() == 1 ? "审核通过，基地已自动创建" : "已驳回");
    }
}
