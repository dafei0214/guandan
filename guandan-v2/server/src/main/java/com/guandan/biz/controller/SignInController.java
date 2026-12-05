package com.guandan.biz.controller;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 签到记录（只读） */
@RestController
@RequestMapping("/api/admin/gd/signIn")
@RequiredArgsConstructor
public class SignInController extends BaseCrudController<GdSignInService, GdSignIn> {
    @Override public String permPrefix() { return "gd:signIn"; }
    @Override public String moduleName() { return "签到记录"; }
    private final NameHelper nameHelper;

    @Override
    protected void fill(List<GdSignIn> list) { nameHelper.members(list, GdSignIn::getMemberId, GdSignIn::setMemberName); }

    @Override
    protected void beforeSave(GdSignIn e, boolean isAdd) { throw new BizException("签到由会员在 H5 完成，后台仅可查看"); }
}
