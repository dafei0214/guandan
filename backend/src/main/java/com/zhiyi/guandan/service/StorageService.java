package com.zhiyi.guandan.service;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * MinIO 对象存储服务（支持本地文件目录平滑降级）
 */
@Service
public class StorageService {
    @Value("${app.minio.enabled:false}")
    private boolean minioEnabled;

    @Value("${app.minio.endpoint:http://127.0.0.1:9000}")
    private String endpoint;

    @Value("${app.minio.access-key:guandanadmin}")
    private String accessKey;

    @Value("${app.minio.secret-key:GuandanMinio@2026}")
    private String secretKey;

    @Value("${app.minio.bucket:guandan-assets}")
    private String bucket;

    @Value("${app.storage.local-dir:./data/uploads}")
    private String localDir;

    public String upload(MultipartFile file, String folder) {
        String original = file.getOriginalFilename();
        String ext = (original != null && original.contains("."))
                ? original.substring(original.lastIndexOf("."))
                : ".png";
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String objectName = folder + "/" + datePath + "/" + UUID.randomUUID().toString().replace("-", "") + ext;

        if (minioEnabled) {
            try {
                MinioClient client = MinioClient.builder()
                        .endpoint(endpoint)
                        .credentials(accessKey, secretKey)
                        .build();
                boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
                if (!exists) {
                    client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                }
                try (InputStream is = file.getInputStream()) {
                    client.putObject(PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .stream(is, file.getSize(), -1)
                            .contentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream")
                            .build());
                }
                return endpoint + "/" + bucket + "/" + objectName;
            } catch (Exception ignored) {
                // 降级本地保存
            }
        }

        try {
            Path target = Paths.get(localDir, objectName).toAbsolutePath();
            Files.createDirectories(target.getParent());
            file.transferTo(target.toFile());
            return "/api/files/" + objectName;
        } catch (Exception e) {
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }
    }

    public boolean isMinioHealthy() {
        if (!minioEnabled) return false;
        try {
            MinioClient client = MinioClient.builder()
                    .endpoint(endpoint)
                    .credentials(accessKey, secretKey)
                    .build();
            client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isMinioEnabled() {
        return minioEnabled;
    }

    public File resolveLocalFile(String relativePath) {
        Path base = Paths.get(localDir).toAbsolutePath().normalize();
        Path resolved = base.resolve(relativePath).normalize();
        if (!resolved.startsWith(base)) {
            throw new SecurityException("非法文件路径访问");
        }
        return resolved.toFile();
    }
}
