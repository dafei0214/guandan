package com.zhiyi.guandan.controller.sys;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyi.guandan.common.*;
import com.zhiyi.guandan.entity.sys.SysConfig;
import com.zhiyi.guandan.entity.sys.SysDictData;
import com.zhiyi.guandan.entity.sys.SysDictType;
import com.zhiyi.guandan.mapper.SysConfigMapper;
import com.zhiyi.guandan.mapper.SysDictDataMapper;
import com.zhiyi.guandan.mapper.SysDictTypeMapper;
import com.zhiyi.guandan.util.ExcelUtil;
import com.zhiyi.guandan.util.SortHelper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/sys")
@RequiredArgsConstructor
public class SysDictConfigController {
    private final SysDictTypeMapper dictTypeMapper;
    private final SysDictDataMapper dictDataMapper;
    private final SysConfigMapper configMapper;

    // ==================== 字典类型与数据项 ====================
    @GetMapping("/dicts")
    @RequirePerm("sys:dict:list")
    public R<PageResult<SysDictType>> listDictTypes(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<SysDictType> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("dict_name", keyword).or().like("dict_type", keyword));
        }
        if (status != null) qw.eq("status", status);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "dictName", "dict_name", "dictType", "dict_type", "status", "status", "createTime", "create_time"));
        return R.ok(PageResult.of(dictTypeMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @PostMapping("/dicts")
    @RequirePerm("sys:dict:add")
    @OperLog(module = "字典管理", type = "新增", summary = "新增字典类型")
    public R<SysDictType> addDictType(@RequestBody SysDictType entity) {
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        if (entity.getStatus() == null) entity.setStatus(1);
        dictTypeMapper.insert(entity);
        return R.ok("新增成功", entity);
    }

    @PutMapping("/dicts/{id}")
    @RequirePerm("sys:dict:edit")
    @OperLog(module = "字典管理", type = "修改", summary = "更新字典类型")
    public R<SysDictType> updateDictType(@PathVariable Long id, @RequestBody SysDictType entity) {
        entity.setId(id);
        entity.setUpdateTime(LocalDateTime.now());
        dictTypeMapper.updateById(entity);
        return R.ok("更新成功", entity);
    }

    @DeleteMapping("/dicts/{id}")
    @RequirePerm("sys:dict:delete")
    @OperLog(module = "字典管理", type = "删除", summary = "删除字典类型及其数据项")
    public R<Void> deleteDictType(@PathVariable Long id) {
        SysDictType dt = dictTypeMapper.selectById(id);
        if (dt != null) {
            dictDataMapper.delete(new LambdaQueryWrapper<SysDictData>().eq(SysDictData::getDictType, dt.getDictType()));
            dictTypeMapper.deleteById(id);
        }
        return R.ok("删除成功", null);
    }

    @GetMapping("/dicts/{dictType}/data")
    public R<List<SysDictData>> listDictData(@PathVariable String dictType) {
        return R.ok(dictDataMapper.selectList(
                new LambdaQueryWrapper<SysDictData>()
                        .eq(SysDictData::getDictType, dictType)
                        .orderByAsc(SysDictData::getSortOrder, SysDictData::getId)));
    }

    @PostMapping("/dicts/data")
    @RequirePerm("sys:dict:add")
    @OperLog(module = "字典管理", type = "新增", summary = "新增字典数据项")
    public R<SysDictData> addDictData(@RequestBody SysDictData data) {
        data.setCreateTime(LocalDateTime.now());
        if (data.getStatus() == null) data.setStatus(1);
        if (data.getSortOrder() == null) data.setSortOrder(1);
        dictDataMapper.insert(data);
        return R.ok("新增字典项成功", data);
    }

    @PutMapping("/dicts/data/{id}")
    @RequirePerm("sys:dict:edit")
    @OperLog(module = "字典管理", type = "修改", summary = "更新字典数据项")
    public R<SysDictData> updateDictData(@PathVariable Long id, @RequestBody SysDictData data) {
        data.setId(id);
        dictDataMapper.updateById(data);
        return R.ok("更新字典项成功", data);
    }

    @DeleteMapping("/dicts/data/{id}")
    @RequirePerm("sys:dict:delete")
    @OperLog(module = "字典管理", type = "删除", summary = "删除字典数据项")
    public R<Void> deleteDictData(@PathVariable Long id) {
        dictDataMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @GetMapping("/dicts/export")
    @RequirePerm("sys:dict:export")
    @OperLog(module = "字典管理", type = "导出", summary = "导出数据字典清单")
    public void exportDicts(HttpServletResponse response) throws IOException {
        List<SysDictData> items = dictDataMapper.selectList(new QueryWrapper<SysDictData>().orderByAsc("dict_type", "sort_order"));
        List<String> headers = List.of("ID", "字典编码", "标签名", "键值", "样式", "排序", "状态", "备注");
        List<List<Object>> rows = items.stream().map(d -> List.<Object>of(
                d.getId(), d.getDictType(), d.getDictLabel(), d.getDictValue(),
                Objects.toString(d.getCssClass(), ""), d.getSortOrder(),
                Integer.valueOf(1).equals(d.getStatus()) ? "正常" : "停用", Objects.toString(d.getRemark(), "")
        )).toList();
        ExcelUtil.writeExcel(response, "系统数据字典清单", "数据字典", headers, rows);
    }

    // ==================== 系统参数配置 ====================
    @GetMapping("/configs")
    @RequirePerm("sys:config:list")
    public R<PageResult<SysConfig>> listConfigs(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String configGroup,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<SysConfig> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("config_name", keyword).or().like("config_key", keyword).or().like("config_value", keyword));
        }
        if (configGroup != null && !configGroup.isBlank()) qw.eq("config_group", configGroup);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "configName", "config_name", "configKey", "config_key",
                "configGroup", "config_group", "createTime", "create_time"));
        return R.ok(PageResult.of(configMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @PostMapping("/configs")
    @RequirePerm("sys:config:add")
    @OperLog(module = "参数配置", type = "新增", summary = "新增系统参数")
    public R<SysConfig> addConfig(@RequestBody SysConfig cfg) {
        cfg.setCreateTime(LocalDateTime.now());
        cfg.setUpdateTime(LocalDateTime.now());
        if (cfg.getBuiltIn() == null) cfg.setBuiltIn(0);
        configMapper.insert(cfg);
        return R.ok("新增参数成功", cfg);
    }

    @PutMapping("/configs/{id}")
    @RequirePerm("sys:config:edit")
    @OperLog(module = "参数配置", type = "修改", summary = "调整系统预置参数值")
    public R<SysConfig> updateConfig(@PathVariable Long id, @RequestBody SysConfig cfg) {
        SysConfig exist = configMapper.selectById(id);
        if (exist == null) throw new BusinessException("参数不存在");
        exist.setConfigName(cfg.getConfigName());
        exist.setConfigValue(cfg.getConfigValue());
        exist.setConfigGroup(cfg.getConfigGroup());
        exist.setRemark(cfg.getRemark());
        exist.setUpdateTime(LocalDateTime.now());
        configMapper.updateById(exist);
        return R.ok("参数调整已生效", exist);
    }

    @DeleteMapping("/configs/{id}")
    @RequirePerm("sys:config:delete")
    @OperLog(module = "参数配置", type = "删除", summary = "删除参数配置")
    public R<Void> deleteConfig(@PathVariable Long id) {
        SysConfig exist = configMapper.selectById(id);
        if (exist != null && Integer.valueOf(1).equals(exist.getBuiltIn())) {
            throw new BusinessException("系统预置内置参数不可删除，您可直接修改参数值");
        }
        configMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @GetMapping("/configs/export")
    @RequirePerm("sys:config:export")
    @OperLog(module = "参数配置", type = "导出", summary = "导出系统参数配置表")
    public void exportConfigs(HttpServletResponse response) throws IOException {
        List<SysConfig> list = configMapper.selectList(new QueryWrapper<SysConfig>().orderByDesc("create_time"));
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        List<String> headers = List.of("ID", "参数名称", "参数键名", "参数值", "分组", "内置", "参数说明", "提交时间");
        List<List<Object>> rows = list.stream().map(c -> List.<Object>of(
                c.getId(), c.getConfigName(), c.getConfigKey(), c.getConfigValue(),
                c.getConfigGroup(), Integer.valueOf(1).equals(c.getBuiltIn()) ? "预置" : "自定义",
                Objects.toString(c.getRemark(), ""), c.getCreateTime() != null ? c.getCreateTime().format(fmt) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "系统参数配置表", "参数配置", headers, rows);
    }
}
