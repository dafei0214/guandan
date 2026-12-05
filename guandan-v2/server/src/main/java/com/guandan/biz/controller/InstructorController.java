package com.guandan.biz.controller;

import com.guandan.biz.entity.GdInstructor;
import com.guandan.biz.service.*;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 认证讲师与裁判 IP 档案管理 */
@RestController
@RequestMapping("/api/admin/gd/instructor")
@RequiredArgsConstructor
public class InstructorController extends BaseCrudController<GdInstructorService, GdInstructor> {
    @Override public String permPrefix() { return "gd:instructor"; }
    @Override public String moduleName() { return "讲师与裁判IP"; }
    private final V25BizService v25;

    @Override
    protected void fill(List<GdInstructor> list) {
        Map<Long, String> om = v25.orgNameMap(list.stream().map(GdInstructor::getOrgId).toList());
        list.forEach(x -> x.setOrgName(om.get(x.getOrgId())));
    }
}
