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

/** 会员卡类型 */
@RestController
@RequestMapping("/api/admin/gd/cardType")
@RequiredArgsConstructor
public class CardTypeController extends BaseCrudController<GdCardTypeService, GdCardType> {
    @Override public String permPrefix() { return "gd:cardType"; }
    @Override public String moduleName() { return "会员卡类型"; }
    @Override
    protected void beforeSave(GdCardType t, boolean isAdd) {
        if (isAdd && (t.getPrice() == null || t.getFreeTimes() == null || t.getValidDays() == null)) throw new BizException("请填写售价、免费次数和有效天数");
        if (isAdd) { if (t.getStatus() == null) t.setStatus(0); if (t.getSort() == null) t.setSort(0); }
    }
}
