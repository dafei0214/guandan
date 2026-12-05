package com.guandan.common.excel;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import com.guandan.common.exception.BizException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Excel 导入导出工具（EasyExcel） */
public final class ExcelUtils {
    /** 模板中排除的系统字段 */
    public static final Set<String> TEMPLATE_EXCLUDE = new HashSet<>(Arrays.asList("id", "createTime", "updateTime", "createBy", "updateBy"));

    private ExcelUtils() {}

    public static <T> void export(HttpServletResponse resp, String name, Class<T> cls, List<T> data) {
        write(resp, name, cls, data, Collections.emptySet());
    }

    public static <T> void template(HttpServletResponse resp, String name, Class<T> cls, Set<String> extraExclude) {
        Set<String> ex = new HashSet<>(TEMPLATE_EXCLUDE);
        if (extraExclude != null) ex.addAll(extraExclude);
        write(resp, name + "导入模板", cls, Collections.emptyList(), ex);
    }

    private static <T> void write(HttpServletResponse resp, String name, Class<T> cls, List<T> data, Set<String> exclude) {
        java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
        try {
            EasyExcel.write(buf, cls)
                    .excludeColumnFieldNames(exclude)
                    .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                    .sheet(name).doWrite(data);
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(ExcelUtils.class).error("导出失败", e);
            throw new BizException("导出失败：" + (e.getCause() != null ? e.getCause().getMessage() : e.getMessage()));
        }
        try {
            resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            resp.setCharacterEncoding("utf-8");
            String fn = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
            resp.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fn + ".xlsx");
            resp.setContentLength(buf.size());
            buf.writeTo(resp.getOutputStream());
        } catch (Exception e) {
            throw new BizException("导出失败：" + e.getMessage());
        }
    }

    /** 单次 Excel 导入最大行数上限，防止超大文件触发内存溢出 */
    public static final int MAX_IMPORT_ROWS = 5000;

    public static <T> List<T> read(MultipartFile file, Class<T> cls) {
        if (file == null || file.isEmpty()) throw new BizException("请选择要导入的文件");
        String n = Optional.ofNullable(file.getOriginalFilename()).orElse("").toLowerCase();
        String ext = n.endsWith(".xlsx") ? "xlsx" : (n.endsWith(".xls") ? "xls" : "");
        if (ext.isEmpty()) throw new BizException("仅支持 xlsx / xls 格式");
        try {
            byte[] head = new byte[8];
            int nr;
            try (java.io.InputStream probe = file.getInputStream()) { nr = probe.read(head); }
            if (!com.guandan.system.controller.FileController.matchesMagicBytes(ext, head, Math.max(0, nr))) {
                throw new BizException("文件内容与 ." + ext + " 格式不匹配，请使用下载的标准模板");
            }
            List<T> rows = EasyExcel.read(file.getInputStream()).head(cls).sheet().doReadSync();
            if (rows != null && rows.size() > MAX_IMPORT_ROWS) {
                throw new BizException("单次最多导入 " + MAX_IMPORT_ROWS + " 行数据，请分批导入");
            }
            return rows;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("文件解析失败，请使用下载的模板填写：" + e.getMessage());
        }
    }
}
