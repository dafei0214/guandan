package com.guandan.system.controller;

import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.storage.StorageService;
import com.guandan.system.entity.SysFile;
import com.guandan.system.service.SysFileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** 文件上传与访问 */
@RestController
@RequiredArgsConstructor
public class FileController {
    private static final Set<String> ALLOWED = Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp", "pdf", "doc", "docx", "xls", "xlsx", "txt", "zip");
    private final StorageService storage;
    private final SysFileService fileService;

    @PostMapping("/api/common/upload")
    public R<Map<String, String>> upload(@RequestParam("file") MultipartFile file, @RequestParam(defaultValue = "common") String bizType) throws Exception {
        SecurityUtils.required();
        if (file.isEmpty()) throw new BizException("请选择文件");
        String name = Optional.ofNullable(file.getOriginalFilename()).orElse("file");
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOWED.contains(ext)) throw new BizException("不支持的文件类型：" + ext);
        String objectName = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd")) + "/"
                + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try (InputStream in = file.getInputStream()) {
            storage.put(objectName, in, file.getSize(), file.getContentType());
        }
        String url = "/api/files/" + objectName;
        SysFile f = new SysFile();
        f.setOriginalName(name);
        f.setObjectName(objectName);
        f.setUrl(url);
        f.setFileSize(file.getSize());
        f.setContentType(file.getContentType());
        f.setStorage(storage.type());
        String safeBiz = bizType == null ? "common" : bizType.replaceAll("[^A-Za-z0-9_-]", "");
        f.setBizType(safeBiz.isEmpty() ? "common" : (safeBiz.length() > 32 ? safeBiz.substring(0, 32) : safeBiz));
        f.setUploader(SecurityUtils.username());
        fileService.save(f);
        Map<String, String> r = new HashMap<>();
        r.put("url", url);
        r.put("name", name);
        return R.ok(r);
    }

    @Anonymous
    @GetMapping("/api/files/**")
    public void view(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String objectName = storage.sanitizeObjectName(req.getRequestURI().substring("/api/files/".length()));
        String lower = objectName.toLowerCase();
        String ct = lower.endsWith(".png") ? "image/png" : lower.endsWith(".gif") ? "image/gif" : lower.endsWith(".webp") ? "image/webp"
                : (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) ? "image/jpeg" : lower.endsWith(".pdf") ? "application/pdf" : "application/octet-stream";
        resp.setContentType(ct);
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Cache-Control", "max-age=604800");
        if ("application/octet-stream".equals(ct)) {
            String fname = objectName.contains("/") ? objectName.substring(objectName.lastIndexOf('/') + 1) : objectName;
            resp.setHeader("Content-Disposition", "attachment; filename=\"" + fname.replace("\"", "") + "\"");
        }
        if (objectName.startsWith("seed/")) {
            // 内置演示图片（随程序打包）
            try (InputStream in = new org.springframework.core.io.ClassPathResource(objectName).getInputStream()) {
                in.transferTo(resp.getOutputStream());
                return;
            } catch (Exception e) {
                resp.setStatus(404);
                return;
            }
        }
        try (InputStream in = storage.get(objectName)) {
            in.transferTo(resp.getOutputStream());
        }
    }
}
