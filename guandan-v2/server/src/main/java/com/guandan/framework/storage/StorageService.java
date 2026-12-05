package com.guandan.framework.storage;

import com.guandan.common.exception.BizException;
import io.minio.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.InputStream;
import java.nio.file.*;

/**
 * 文件存储：默认使用 MinIO；配置 guandan.storage.type=local 时使用本地磁盘（开发演示用）。
 * 文件统一通过 /api/files/{objectName} 访问，前端无需感知存储介质。
 */
@Slf4j
@Service
public class StorageService {
    @Value("${guandan.storage.type:minio}") private String type;
    @Value("${guandan.storage.local-path:./data/upload}") private String localPath;
    @Value("${guandan.minio.endpoint}") private String endpoint;
    @Value("${guandan.minio.access-key}") private String accessKey;
    @Value("${guandan.minio.secret-key}") private String secretKey;
    @Value("${guandan.minio.bucket}") private String bucket;

    private MinioClient client;

    @PostConstruct
    public void init() {
        if (isMinio()) {
            client = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
            try { ensureBucket(); } catch (Exception e) { log.warn("MinIO 暂不可用，将在健康检查任务中自动重试：{}", e.getMessage()); }
        }
    }

    public boolean isMinio() { return "minio".equalsIgnoreCase(type); }
    public String type() { return isMinio() ? "minio" : "local"; }

    /** 确保存储桶存在（健康检查任务调用以实现自动恢复） */
    public void ensureBucket() throws Exception {
        if (!isMinio()) { Files.createDirectories(Paths.get(localPath)); return; }
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            log.info("已创建 MinIO 存储桶 {}", bucket);
        }
    }

    public boolean healthy() {
        try {
            if (isMinio()) return client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            return Files.isWritable(Paths.get(localPath)) || Files.createDirectories(Paths.get(localPath)) != null;
        } catch (Exception e) { return false; }
    }

    /** 校验对象键安全，禁止空值、空字节、反斜杠、绝对路径与目录穿越 */
    public String sanitizeObjectName(String objectName) {
        if (objectName == null || objectName.isBlank()) throw new BizException("非法文件路径");
        String s = objectName.trim();
        if (s.indexOf('\0') >= 0 || s.contains("\\") || s.contains("..") || s.startsWith("/") || s.contains(":")) {
            throw new BizException("非法文件路径");
        }
        return s;
    }

    private Path resolveSafeLocal(String objectName) {
        String safe = sanitizeObjectName(objectName);
        Path base = Paths.get(localPath).toAbsolutePath().normalize();
        Path target = base.resolve(safe).normalize();
        if (!target.startsWith(base) || target.equals(base)) {
            throw new BizException("非法文件路径");
        }
        return target;
    }

    public void put(String objectName, InputStream in, long size, String contentType) {
        String safe = sanitizeObjectName(objectName);
        try {
            if (isMinio()) {
                client.putObject(PutObjectArgs.builder().bucket(bucket).object(safe)
                        .stream(in, size, -1).contentType(contentType).build());
            } else {
                Path p = resolveSafeLocal(safe);
                Files.createDirectories(p.getParent());
                Files.copy(in, p, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("文件上传失败：" + e.getMessage());
        }
    }

    public InputStream get(String objectName) {
        String safe = sanitizeObjectName(objectName);
        try {
            if (isMinio()) return client.getObject(GetObjectArgs.builder().bucket(bucket).object(safe).build());
            Path p = resolveSafeLocal(safe);
            if (!Files.isRegularFile(p)) throw new BizException(404, "文件不存在");
            return Files.newInputStream(p);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(404, "文件不存在");
        }
    }

    public void remove(String objectName) {
        try {
            String safe = sanitizeObjectName(objectName);
            if (isMinio()) client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(safe).build());
            else Files.deleteIfExists(resolveSafeLocal(safe));
        } catch (Exception e) {
            log.warn("删除文件失败 {}", objectName);
        }
    }
}
