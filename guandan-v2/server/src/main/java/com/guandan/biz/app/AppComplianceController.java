package com.guandan.biz.app;

import com.guandan.biz.entity.GdMemberRealAuth;
import com.guandan.biz.entity.GdRefundRule;
import com.guandan.biz.service.RealAuthComplianceService;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** H5 / 小程序端：公开合规声明、首审灰度开关、可配置退款规则与渐进式实名认证 */
@RestController
@RequestMapping("/api/app/compliance")
@RequiredArgsConstructor
public class AppComplianceController {
    private final RealAuthComplianceService complianceService;

    @Data
    public static class RealAuthBody {
        private String realName;
        private String idCard;
    }

    @Anonymous
    @GetMapping("/public")
    public R<Map<String, Object>> publicProfile() {
        return R.ok(complianceService.publicProfile());
    }

    @Anonymous
    @GetMapping("/refund-rules")
    public R<List<GdRefundRule>> refundRules() {
        return R.ok(complianceService.activeRefundRules());
    }

    @GetMapping("/real-auth")
    public R<Map<String, Object>> myRealAuth() {
        return R.ok(complianceService.myRealAuth(SecurityUtils.userId()));
    }

    @PostMapping("/real-auth")
    public R<GdMemberRealAuth> submitRealAuth(@RequestBody RealAuthBody b) {
        GdMemberRealAuth rec = complianceService.submitRealAuth(SecurityUtils.userId(), b.getRealName(), b.getIdCard());
        String msg = Integer.valueOf(1).equals(rec.getStatus())
                ? (rec.getRewardBeans() != null && rec.getRewardBeans() > 0
                    ? "实名认证通过，已发放 " + rec.getRewardBeans() + " 掼豆"
                    : "实名认证已通过")
                : "实名申请已提交，请等待人工审核";
        return R.ok(msg, rec);
    }
}
