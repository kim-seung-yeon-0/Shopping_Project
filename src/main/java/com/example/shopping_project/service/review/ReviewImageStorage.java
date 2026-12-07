package com.example.shopping_project.service.review;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

// 리뷰 사진 파일 저장/삭제
@Component
public class ReviewImageStorage {

    public static final String URL_PREFIX = "/uploads/reviews/";

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("jpg", "jpeg", "png", "gif", "webp");

    private static final long MAX_SIZE = 5L * 1024 * 1024; // 5MB

    private final Path uploadDir;

    public ReviewImageStorage(
            @Value("${review.upload-dir:uploads/reviews}") String uploadDir) {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    // 사진 저장 후 화면에서 쓸 URL 반환 (파일이 없으면 null)
    public String store(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            return null;
        }

        if (file.getSize() > MAX_SIZE) {
            throw new IllegalArgumentException("리뷰 사진은 5MB 이하만 올릴 수 있습니다.");
        }

        String contentType = file.getContentType();

        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("이미지 파일만 올릴 수 있습니다.");
        }

        String extension = getExtension(file.getOriginalFilename());

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                    "jpg, png, gif, webp 형식의 사진만 올릴 수 있습니다.");
        }

        // 원래 파일명은 쓰지 않고 UUID로 저장 (경로 조작 방지)
        String fileName = UUID.randomUUID() + "." + extension;

        try {
            Files.createDirectories(uploadDir);

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, uploadDir.resolve(fileName),
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("리뷰 사진 저장에 실패했습니다.", e);
        }

        return URL_PREFIX + fileName;
    }

    // 저장된 사진 삭제 (실패해도 리뷰 처리는 계속 진행)
    public void delete(String imageUrl) {

        if (imageUrl == null || !imageUrl.startsWith(URL_PREFIX)) {
            return;
        }

        String fileName = imageUrl.substring(URL_PREFIX.length());

        if (fileName.contains("/") || fileName.contains("\\") || fileName.contains("..")) {
            return;
        }

        try {
            Files.deleteIfExists(uploadDir.resolve(fileName));
        } catch (IOException ignored) {
            // 파일 삭제 실패는 무시
        }
    }

    private String getExtension(String fileName) {

        if (fileName == null) {
            return "";
        }

        int dot = fileName.lastIndexOf('.');

        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }

        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
