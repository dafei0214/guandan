package com.zhiyi.guandan.config;

import com.zhiyi.guandan.common.BusinessException;
import com.zhiyi.guandan.common.RequirePerm;
import com.zhiyi.guandan.common.UserContext;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class PermissionAspect {
    @Before("@annotation(requirePerm)")
    public void checkPermission(RequirePerm requirePerm) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            throw new BusinessException(401, "未登录或会话已过期");
        }
        if (user.isSuperAdmin()) {
            return;
        }
        if (!user.getPermissions().contains(requirePerm.value())) {
            throw new BusinessException(403, "权限不足：缺少操作权限 [" + requirePerm.value() + "]");
        }
    }
}
