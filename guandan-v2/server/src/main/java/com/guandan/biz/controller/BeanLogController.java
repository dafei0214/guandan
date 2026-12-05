package com.guandan.biz.controller;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 掼豆流水：查询与后台调整 */
@RestController
@RequestMapping("/api/admin/gd/beanLog")
@RequiredArgsConstructor
public class BeanLogController extends BaseCrudController<GdBeanLogService, GdBeanLog> {
    @Override public String permPrefix() { return "gd:beanLog"; }
    @Override public String moduleName() { return "掼豆流水"; }
    private final NameHelper nameHelper;
    private final BeanService beanService;

    @Override
    protected void fill(List<GdBeanLog> list) { nameHelper.members(list, GdBeanLog::getMemberId, GdBeanLog::setMemberName); }

    /** 后台新增 = 调整掼豆 */
    @Override
    @PostMapping
    @Perm("@:add")
    @Log(title = "调整掼豆", type = Log.BizType.UPDATE)
    public R<GdBeanLog> add(@RequestBody GdBeanLog b) {
        if (b.getMemberId() == null || b.getChangeBeans() == null || b.getChangeBeans() == 0) throw new BizException("请选择会员并填写非零调整数量");
        if (b.getRemark() == null || b.getRemark().isBlank()) throw new BizException("请填写调整原因");
        int after = beanService.change(b.getMemberId(), b.getChangeBeans(), BeanService.S_ADJUST, null, null, "后台调整：" + b.getRemark());
        return R.ok("已调整，当前掼豆 " + after, null);
    }

    @Override
    protected void beforeSave(GdBeanLog e, boolean isAdd) { throw new BizException("掼豆流水不支持修改，如需更正请“调整掼豆”"); }

    @Override
    protected void beforeDelete(List<Long> ids) { throw new BizException("掼豆流水不能删除，如需更正请“调整掼豆”"); }
}
