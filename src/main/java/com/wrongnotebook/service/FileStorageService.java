package com.wrongnotebook.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.UUID;

/**
 * 文件系统图片存储服务
 */
@Service
@Slf4j
public class FileStorageService {

    @Value("${storage.upload-dir:./uploads/images}")
    private String uploadDir;

    private Path uploadPath;

    @PostConstruct
    public void init() {
        uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(uploadPath);
            log.info("📁 Upload directory initialized: {}", uploadPath);
        } catch (IOException e) {
            throw new RuntimeException("Could not create upload directory", e);
        }
    }

    /**
     * 将 Base64 图片保存到文件系统
     * @param base64Data Base64 编码的图片数据（可含 data URL 前缀）
     * @param mimeType MIME 类型
     * @return 存储的相对路径
     */
    public String storeBase64Image(String base64Data, String mimeType) {
        // Remove data URL prefix
        String data = base64Data;
        if (data.startsWith("data:")) {
            int commaIdx = data.indexOf(",");
            if (commaIdx > 0) data = data.substring(commaIdx + 1);
        }

        String extension = getExtension(mimeType);
        String filename = UUID.randomUUID() + "." + extension;
        Path targetPath = uploadPath.resolve(filename);

        try {
            byte[] bytes = Base64.getDecoder().decode(data);
            Files.write(targetPath, bytes);
            log.info("💾 Image saved: {} ({} bytes)", filename, bytes.length);
            return filename;
        } catch (IOException e) {
            throw new RuntimeException("Failed to store image: " + e.getMessage(), e);
        }
    }

    /**
     * 读取图片文件为 Base64
     */
    public String loadImageAsBase64(String filename) {
        Path filePath = uploadPath.resolve(filename).normalize();
        try {
            byte[] bytes = Files.readAllBytes(filePath);
            return Base64.getEncoder().encodeToString(bytes);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load image: " + filename, e);
        }
    }

    /**
     * 删除图片文件
     */
    public void deleteImage(String filename) {
        if (filename == null || filename.isBlank()) return;
        Path filePath = uploadPath.resolve(filename).normalize();
        try {
            Files.deleteIfExists(filePath);
            log.info("🗑️ Image deleted: {}", filename);
        } catch (IOException e) {
            log.warn("Failed to delete image: {}", filename, e);
        }
    }

    private String getExtension(String mimeType) {
        if (mimeType == null) return "jpg";
        return switch (mimeType.toLowerCase()) {
            case "image/png" -> "png";
            case "image/gif" -> "gif";
            case "image/webp" -> "webp";
            case "image/bmp" -> "bmp";
            case "application/pdf" -> "pdf";
            default -> "jpg";
        };
    }
}
