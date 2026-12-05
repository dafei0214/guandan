package com.guandan.framework.crud;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.common.excel.ExcelUtils;
import com.guandan.common.exception.BizException;
import com.guandan.common.utils.QueryUtils;
import com.guandan.framework.auth.SecurityUtils;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.GenericTypeResolver;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

/**
 * 通用增删改查控制器：分页/详情/新增/修改/删除/导出/导入/模板下载。
 * 子类通过覆写钩子方法扩展查询条件、关联字段填充、保存前校验。
 * 权限标识：{permPrefix}:list|query|add|edit|remove|export|import
 */
public abstract class BaseCrudController<S extends IService<T>, T extends BaseEntity> {
    @Autowired
    protected S service;

    private final Class<T> entityClass;

    @SuppressWarnings("unchecked")
    protected BaseCrudController() {
        Class<?>[] types = GenericTypeResolver.resolveTypeArguments(getClass(), BaseCrudController.class);
        this.entityClass = (Class<T>) Objects.requireNonNull(types)[1];
    }

    /** 权限前缀，如 gd:base */
    public abstract String permPrefix();

    /** 模块名称，用于日志与导出文件名 */
    public abstract String moduleName();

    protected Class<T> entityClass() { return entityClass; }

    /** 扩展查询条件 */
    protected void customQuery(QueryWrapper<T> qw, Map<String, String> params) {}

    /** 列表数据填充关联字段（如名称） */
    protected void fill(List<T> list) {}

    /** 保存前校验/处理，isAdd=true 为新增 */
    protected void beforeSave(T entity, boolean isAdd) {}

    /** 保存后处理（如关联表维护） */
    protected void afterSave(T entity, boolean isAdd) {}

    /** 删除前校验 */
    protected void beforeDelete(List<Long> ids) {}

    /** 导入时额外排除的模板字段 */
    protected Set<String> templateExclude() { return Collections.emptySet(); }

    /**
     * 数据范围字段（数据库列名），如 base_id；基地馆长账号只能访问该列等于其所属基地的数据。
     * 返回 null 表示该模块不做数据范围限制。
     */
    protected String scopeColumn() { return null; }

    protected QueryWrapper<T> buildQuery(Map<String, String> params) {
        QueryWrapper<T> qw = QueryUtils.build(entityClass, params);
        customQuery(qw, params);
        Long scope = SecurityUtils.scopeBaseId();
        if (scope != null && scopeColumn() != null) qw.eq(scopeColumn(), scope);
        return qw;
    }

    /** 校验单条数据是否在当前账号的数据范围内 */
    protected void checkScope(T t) {
        Long scope = SecurityUtils.scopeBaseId();
        if (scope == null || scopeColumn() == null || t == null) return;
        String prop = com.baomidou.mybatisplus.core.toolkit.StringUtils.underlineToCamel(scopeColumn());
        Object v = new org.springframework.beans.BeanWrapperImpl(t).getPropertyValue(prop);
        if (v == null || !scope.equals(((Number) v).longValue())) throw new BizException(403, "无权访问其他基地的数据");
    }

    @GetMapping("/page")
    @Perm("@:list")
    public R<PageResult<T>> page(@RequestParam Map<String, String> params) {
        long current = Long.parseLong(params.getOrDefault("pageNum", "1"));
        long size = Math.min(Long.parseLong(params.getOrDefault("pageSize", "10")), 500);
        Page<T> page = service.page(new Page<>(current, size), buildQuery(params));
        fill(page.getRecords());
        return R.ok(PageResult.of(page));
    }

    @GetMapping("/list")
    @Perm("@:list")
    public R<List<T>> list(@RequestParam Map<String, String> params) {
        QueryWrapper<T> qw = buildQuery(params);
        qw.last("limit 1000");
        List<T> list = service.list(qw);
        fill(list);
        return R.ok(list);
    }

    @GetMapping("/{id}")
    @Perm("@:query")
    public R<T> get(@PathVariable Long id) {
        T t = service.getById(id);
        if (t == null) throw new BizException("数据不存在或已删除");
        checkScope(t);
        fill(new ArrayList<>(List.of(t)));
        return R.ok(t);
    }

    /** 只读账本开关：返回 true 时禁止通用增删改与导入（仅允许专用业务接口操作） */
    protected boolean readOnly() { return false; }

    private void assertWritable() {
        if (readOnly()) throw new BizException(403, moduleName() + "为只读账本，禁止直接增删改或导入");
    }

    @PostMapping
    @Perm("@:add")
    @Transactional(rollbackFor = Exception.class)
    @Log(type = Log.BizType.INSERT)
    public R<T> add(@RequestBody T entity) {
        assertWritable();
        entity.setId(null);
        beforeSave(entity, true);
        service.save(entity);
        afterSave(entity, true);
        return R.ok(entity);
    }

    @PutMapping
    @Perm("@:edit")
    @Transactional(rollbackFor = Exception.class)
    @Log(type = Log.BizType.UPDATE)
    public R<Void> edit(@RequestBody T entity) {
        assertWritable();
        if (entity.getId() == null) throw new BizException("缺少主键");
        checkScope(service.getById(entity.getId()));
        beforeSave(entity, false);
        service.updateById(entity);
        afterSave(entity, false);
        return R.ok();
    }

    @DeleteMapping("/{ids}")
    @Perm("@:remove")
    @Log(type = Log.BizType.DELETE)
    @Transactional(rollbackFor = Exception.class)
    public R<Void> remove(@PathVariable List<Long> ids) {
        assertWritable();
        service.listByIds(ids).forEach(this::checkScope);
        beforeDelete(ids);
        service.removeByIds(ids);
        return R.ok();
    }

    @GetMapping("/export")
    @Perm("@:export")
    @Log(type = Log.BizType.EXPORT, saveParam = false)
    public void export(@RequestParam Map<String, String> params, HttpServletResponse resp) {
        QueryWrapper<T> qw = buildQuery(params);
        qw.last("limit 10000");
        List<T> list = service.list(qw);
        fill(list);
        ExcelUtils.export(resp, moduleName(), entityClass, list);
    }

    @GetMapping("/template")
    @Perm("@:import")
    public void template(HttpServletResponse resp) {
        ExcelUtils.template(resp, moduleName(), entityClass, templateExclude());
    }

    @PostMapping("/import")
    @Perm("@:import")
    @Log(type = Log.BizType.IMPORT, saveParam = false)
    @Transactional(rollbackFor = Exception.class)
    public R<Void> importData(@RequestParam("file") MultipartFile file) {
        assertWritable();
        List<T> rows = ExcelUtils.read(file, entityClass);
        if (rows.isEmpty()) throw new BizException("导入文件中没有数据");
        int line = 1;
        for (T row : rows) {
            line++;
            row.setId(null);
            try {
                beforeSave(row, true);
                service.save(row);
                afterSave(row, true);
            } catch (BizException e) {
                throw new BizException("第 " + line + " 行：" + e.getMessage());
            }
        }
        return R.okMsg("成功导入 " + rows.size() + " 条数据");
    }
}
