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

/** 会员持卡 */
@RestController
@RequestMapping("/api/admin/gd/memberCard")
@RequiredArgsConstructor
public class MemberCardController extends BaseCrudController<GdMemberCardService, GdMemberCard> {
    @Override public String permPrefix() { return "gd:memberCard"; }
    @Override public String moduleName() { return "会员持卡"; }
    private final NameHelper nameHelper;
    private final CardBizService cardBizService;

    @Data
    public static class VerifyBody { private Long memberCardId; private Integer times; private String remark; }

    @Override protected String scopeColumn() { return "base_id"; }

    @Data
    public static class AdjustBody { private Long memberCardId; private Integer delta; private String reason; }

    @Override
    protected void fill(List<GdMemberCard> list) {
        nameHelper.members(list, GdMemberCard::getMemberId, GdMemberCard::setMemberName);
        nameHelper.bases(list, GdMemberCard::getBaseId, GdMemberCard::setBaseName);
    }

    @Override
    protected void beforeSave(GdMemberCard c, boolean isAdd) {
        if (isAdd) throw new BizException("会员卡请通过“开卡订单”发放");
        c.setMemberId(null); c.setCardNo(null); c.setOrderId(null);
    }

    /** 后台扣次 */
    @PostMapping("/verify")
    @Perm("@:verify")
    @Log(title = "后台扣次", type = Log.BizType.UPDATE)
    public R<Void> verify(@RequestBody VerifyBody b) {
        checkScope(service.getById(b.getMemberCardId()));
        cardBizService.verifyCard(b.getMemberCardId(), b.getTimes() == null ? 1 : b.getTimes(), CardBizService.WAY_ADMIN, SecurityUtils.scopeBaseId(),
                SecurityUtils.get().getNickname(), b.getRemark());
        return R.okMsg("扣次成功");
    }

    /** 调整剩余次数（补发 / 扣回），会通知会员 */
    @PostMapping("/adjust")
    @Perm("@:adjust")
    @Log(title = "会员卡调整次数", type = Log.BizType.UPDATE)
    public R<GdMemberCard> adjust(@RequestBody AdjustBody b) {
        if (b.getDelta() == null) throw new BizException("请输入调整次数");
        checkScope(service.getById(b.getMemberCardId()));
        return R.ok("调整成功", cardBizService.adjustTimes(b.getMemberCardId(), b.getDelta(), b.getReason()));
    }
}
