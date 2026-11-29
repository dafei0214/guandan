package com.zhiyi.guandan.controller.biz;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyi.guandan.common.*;
import com.zhiyi.guandan.entity.biz.GdBase;
import com.zhiyi.guandan.entity.biz.GdBaseApply;
import com.zhiyi.guandan.mapper.GdBaseApplyMapper;
import com.zhiyi.guandan.mapper.GdBaseMapper;
import com.zhiyi.guandan.service.ComplianceService;
import com.zhiyi.guandan.util.ExcelUtil;
import com.zhiyi.guandan.util.SortHelper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/biz")
@RequiredArgsConstructor
public class BaseController {
    private final GdBaseMapper baseMapper;
    private final GdBaseApplyMapper applyMapper;
    private final ComplianceService complianceService;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ==================== 合作基地管理 ====================
    @GetMapping("/bases")
    @RequirePerm("base:list")
    public R<PageResult<GdBase>> listBases(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer recommendFlag,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdBase> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("base_name", keyword).or().like("address", keyword).or().like("contact_name", keyword));
        }
        if (city != null && !city.isBlank()) qw.like("city", city);
        if (status != null) qw.eq("status", status);
        if (recommendFlag != null) qw.eq("recommend_flag", recommendFlag);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "baseName", "base_name", "city", "city",
                "tableCount", "table_count", "rating", "rating", "status", "status", "createTime", "create_time"));
        return R.ok(PageResult.of(baseMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @GetMapping("/bases/options")
    public R<List<GdBase>> baseOptions() {
        return R.ok(baseMapper.selectList(new LambdaQueryWrapper<GdBase>()
                .eq(GdBase::getStatus, 1)
                .orderByDesc(GdBase::getRecommendFlag)
                .orderByAsc(GdBase::getId)));
    }

    @GetMapping("/bases/{id}")
    @RequirePerm("base:list")
    public R<GdBase> baseDetail(@PathVariable Long id) {
        GdBase b = baseMapper.selectById(id);
        if (b == null) throw new BusinessException("合作基地不存在");
        return R.ok(b);
    }

    @PostMapping("/bases")
    @RequirePerm("base:add")
    @OperLog(module = "基地管理", type = "新增", summary = "官方录入新合作竞技基地")
    public R<GdBase> createBase(@RequestBody GdBase entity) {
        if (entity.getBaseName() == null || entity.getAddress() == null) {
            throw new BusinessException("基地名称与详细地址不能为空");
        }
        complianceService.validateGreenText(entity.getBaseName(), entity.getAddress(), entity.getIntro());
        if (entity.getStatus() == null) entity.setStatus(1);
        if (entity.getTableCount() == null) entity.setTableCount(12);
        if (entity.getDefaultFreeTimes() == null) entity.setDefaultFreeTimes(6);
        if (entity.getRecommendFlag() == null) entity.setRecommendFlag(1);
        if (entity.getRating() == null) entity.setRating(new BigDecimal("4.9"));
        if (entity.getCoverUrl() == null || entity.getCoverUrl().isBlank()) entity.setCoverUrl("/images/base-1.svg");
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        baseMapper.insert(entity);
        return R.ok("合作基地录入成功", entity);
    }

    @PutMapping("/bases/{id}")
    @RequirePerm("base:edit")
    @OperLog(module = "基地管理", type = "修改", summary = "编辑合作基地信息与经纬度")
    public R<GdBase> updateBase(@PathVariable Long id, @RequestBody GdBase entity) {
        complianceService.validateGreenText(entity.getBaseName(), entity.getAddress(), entity.getIntro());
        entity.setId(id);
        entity.setUpdateTime(LocalDateTime.now());
        baseMapper.updateById(entity);
        return R.ok("基地信息更新成功", entity);
    }

    @DeleteMapping("/bases/{id}")
    @RequirePerm("base:delete")
    @OperLog(module = "基地管理", type = "删除", summary = "删除合作基地记录")
    public R<Void> deleteBase(@PathVariable Long id) {
        baseMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @GetMapping("/bases/template")
    @RequirePerm("base:import")
    public void baseTemplate(HttpServletResponse response) throws IOException {
        List<String> headers = List.of("基地名称(必填)", "所在城市", "详细地址(必填)", "经度", "纬度", "负责人", "联系电话", "牌桌数", "营业时间", "基地简介");
        List<List<Object>> sample = List.of(
                List.of("南京新街口智弈示范馆", "南京市", "玄武区中山路18号德基侧馆5楼", "118.784120", "32.043180", "张馆长", "025-88886601", 16, "09:00-22:30", "官方绿色智力竞技示范基地")
        );
        ExcelUtil.writeExcel(response, "合作基地批量导入模板", "基地导入模板", headers, sample);
    }

    @PostMapping("/bases/import")
    @RequirePerm("base:import")
    @OperLog(module = "基地管理", type = "导入", summary = "Excel批量导入合作基地信息")
    public R<Map<String, Object>> importBases(@RequestParam("file") MultipartFile file) throws IOException {
        List<List<String>> rows = ExcelUtil.readExcel(file);
        int success = 0;
        for (List<String> r : rows) {
            if (r.size() < 3 || r.get(0).isBlank()) continue;
            complianceService.validateGreenText(r.get(0), r.get(2));
            GdBase b = new GdBase();
            b.setBaseName(r.get(0));
            b.setCity(r.get(1).isBlank() ? "南京市" : r.get(1));
            b.setAddress(r.get(2));
            b.setLongitude(r.size() > 3 && !r.get(3).isBlank() ? new BigDecimal(r.get(3)) : new BigDecimal("118.796877"));
            b.setLatitude(r.size() > 4 && !r.get(4).isBlank() ? new BigDecimal(r.get(4)) : new BigDecimal("32.060255"));
            b.setContactName(r.size() > 5 ? r.get(5) : "");
            b.setContactPhone(r.size() > 6 ? r.get(6) : "");
            b.setTableCount(r.size() > 7 && !r.get(7).isBlank() ? Integer.parseInt(r.get(7)) : 12);
            b.setOpenHours(r.size() > 8 && !r.get(8).isBlank() ? r.get(8) : "09:00-22:30");
            b.setIntro(r.size() > 9 ? r.get(9) : "官方合作绿色竞技基地");
            b.setCoverUrl("/images/base-2.svg");
            b.setDefaultFreeTimes(6);
            b.setRecommendFlag(1);
            b.setRating(new BigDecimal("4.9"));
            b.setStatus(1);
            b.setCreateTime(LocalDateTime.now());
            b.setUpdateTime(LocalDateTime.now());
            baseMapper.insert(b);
            success++;
        }
        return R.ok("批量导入基地成功，共导入 " + success + " 家合作基地", Map.of("success", success));
    }

    @GetMapping("/bases/export")
    @RequirePerm("base:export")
    @OperLog(module = "基地管理", type = "导出", summary = "导出合作基地清单Excel")
    public void exportBases(HttpServletResponse response) throws IOException {
        List<GdBase> list = baseMapper.selectList(new QueryWrapper<GdBase>().orderByDesc("create_time"));
        List<String> headers = List.of("ID", "基地名称", "城市", "详细地址", "经度", "纬度", "负责人", "联系电话", "桌数", "营业时间", "评分", "状态", "提交时间");
        List<List<Object>> rows = list.stream().map(b -> List.<Object>of(
                b.getId(), b.getBaseName(), Objects.toString(b.getCity(), ""), b.getAddress(),
                Objects.toString(b.getLongitude(), ""), Objects.toString(b.getLatitude(), ""),
                Objects.toString(b.getContactName(), ""), Objects.toString(b.getContactPhone(), ""),
                b.getTableCount(), Objects.toString(b.getOpenHours(), ""), Objects.toString(b.getRating(), ""),
                Integer.valueOf(1).equals(b.getStatus()) ? "营业中" : "停业维护",
                b.getCreateTime() != null ? b.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "官方合作基地清单", "合作基地", headers, rows);
    }

    // ==================== 基地入驻申请与审核 ====================
    @GetMapping("/base-applies")
    @RequirePerm("base:apply:list")
    public R<PageResult<GdBaseApply>> listApplies(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer auditStatus,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdBaseApply> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("base_name", keyword).or().like("contact_name", keyword).or().like("address", keyword));
        }
        if (auditStatus != null) qw.eq("audit_status", auditStatus);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "baseName", "base_name", "tableCount", "table_count",
                "auditStatus", "audit_status", "createTime", "create_time"));
        return R.ok(PageResult.of(applyMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @PostMapping("/base-applies")
    @OperLog(module = "基地入驻", type = "提交申请", summary = "用户提交合作基地入驻申请")
    public R<GdBaseApply> submitApply(@RequestBody GdBaseApply apply) {
        if (apply.getBaseName() == null || apply.getAddress() == null || apply.getContactPhone() == null) {
            throw new BusinessException("请填写完整的基地名称、地址与联系电话");
        }
        complianceService.validateGreenText(apply.getBaseName(), apply.getAddress(), apply.getIntro());
        apply.setApplyUserId(UserContext.getUserId());
        apply.setApplyUserName(UserContext.getNickname());
        apply.setAuditStatus(0);
        if (apply.getTableCount() == null) apply.setTableCount(10);
        if (apply.getLongitude() == null) apply.setLongitude(new BigDecimal("118.796877"));
        if (apply.getLatitude() == null) apply.setLatitude(new BigDecimal("32.060255"));
        apply.setCreateTime(LocalDateTime.now());
        applyMapper.insert(apply);
        return R.ok("基地入驻申请已提交，审核结果将在1-2个工作日内通知", apply);
    }

    @PutMapping("/base-applies/{id}/audit")
    @RequirePerm("base:apply:audit")
    @OperLog(module = "基地入驻审核", type = "审核", summary = "审核合作基地入驻申请")
    public R<GdBaseApply> auditApply(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        GdBaseApply apply = applyMapper.selectById(id);
        if (apply == null) throw new BusinessException("入驻申请记录不存在");
        int status = Integer.parseInt(String.valueOf(body.getOrDefault("auditStatus", 1)));
        String remark = String.valueOf(body.getOrDefault("auditRemark", status == 1 ? "资质审核通过，欢迎入驻官方合作基地" : "资料不完整，请修改后重提"));

        apply.setAuditStatus(status);
        apply.setAuditRemark(remark);
        apply.setAuditBy(UserContext.getUsername());
        apply.setAuditTime(LocalDateTime.now());
        applyMapper.updateById(apply);

        // 审核通过自动生成正式合作基地
        if (status == 1) {
            GdBase b = new GdBase();
            b.setBaseName(apply.getBaseName());
            b.setCity(apply.getCity() != null && !apply.getCity().isBlank() ? apply.getCity() : "合作城市");
            b.setAddress(apply.getAddress());
            b.setLongitude(apply.getLongitude() != null ? apply.getLongitude() : new BigDecimal("118.796877"));
            b.setLatitude(apply.getLatitude() != null ? apply.getLatitude() : new BigDecimal("32.060255"));
            b.setContactName(apply.getContactName());
            b.setContactPhone(apply.getContactPhone());
            b.setTableCount(apply.getTableCount());
            b.setOpenHours("09:00-22:30");
            b.setCoverUrl(apply.getLicenseUrl() != null && !apply.getLicenseUrl().isBlank() ? apply.getLicenseUrl() : "/images/base-3.svg");
            b.setDefaultFreeTimes(6);
            b.setRecommendFlag(1);
            b.setRating(new BigDecimal("4.9"));
            b.setIntro(apply.getIntro());
            b.setStatus(1);
            b.setCreateTime(LocalDateTime.now());
            b.setUpdateTime(LocalDateTime.now());
            baseMapper.insert(b);
        }
        return R.ok(status == 1 ? "审核已通过，已自动同步至合作基地列表" : "已驳回该入驻申请", apply);
    }

    @DeleteMapping("/base-applies/{id}")
    @RequirePerm("base:apply:delete")
    @OperLog(module = "基地入驻审核", type = "删除", summary = "删除基地入驻申请")
    public R<Void> deleteApply(@PathVariable Long id) {
        applyMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @GetMapping("/base-applies/export")
    @RequirePerm("base:apply:export")
    @OperLog(module = "基地入驻审核", type = "导出", summary = "导出基地入驻审核台账")
    public void exportApplies(HttpServletResponse response) throws IOException {
        List<GdBaseApply> list = applyMapper.selectList(new QueryWrapper<GdBaseApply>().orderByDesc("create_time"));
        List<String> headers = List.of("申请ID", "基地名称", "城市", "地址", "联系人", "联系电话", "桌数", "审核状态", "审核意见", "审核人", "提交时间");
        List<List<Object>> rows = list.stream().map(a -> List.<Object>of(
                a.getId(), a.getBaseName(), Objects.toString(a.getCity(), ""), a.getAddress(),
                a.getContactName(), a.getContactPhone(), a.getTableCount(),
                a.getAuditStatus() == 0 ? "待审核" : (a.getAuditStatus() == 1 ? "已通过" : "已驳回"),
                Objects.toString(a.getAuditRemark(), ""), Objects.toString(a.getAuditBy(), ""),
                a.getCreateTime() != null ? a.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "基地入驻审核台账", "入驻审核", headers, rows);
    }
}
