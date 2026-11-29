package com.zhiyi.guandan.controller;

import com.zhiyi.guandan.common.R;
import com.zhiyi.guandan.service.StorageService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FileController {
    private final StorageService storageService;

    @GetMapping("/health")
    public R<Map<String, Object>> health() {
        return R.ok(Map.of("status", "UP", "service", "zhiyi-guandan-backend", "time", System.currentTimeMillis()));
    }

    @PostMapping("/files/upload")
    public R<Map<String, String>> upload(@RequestParam("file") MultipartFile file,
                                         @RequestParam(defaultValue = "common") String folder) {
        String url = storageService.upload(file, folder);
        return R.ok("上传成功", Map.of("url", url, "name", file.getOriginalFilename() != null ? file.getOriginalFilename() : "file"));
    }

    @GetMapping("/files/**")
    public ResponseEntity<Resource> serveFile(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String rel = uri.substring("/api/files/".length());
        File file = storageService.resolveLocalFile(rel);
        if (!file.exists() || !file.isFile()) {
            return ResponseEntity.notFound().build();
        }
        String contentType = "application/octet-stream";
        try {
            String probed = Files.probeContentType(file.toPath());
            if (probed != null) contentType = probed;
        } catch (Exception ignored) {
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .body(new FileSystemResource(file));
    }
}
