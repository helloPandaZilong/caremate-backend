package com.caremate.global.util;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * 협업 인터페이스 합의: 1번이 S3 기반 정식 구현 제공 예정.
 * 현재는 로컬 디스크 저장 스텁이며, 메서드 시그니처(upload(file, path) -> String url)는 합의 형태 유지.
 */
@Component
public class FileUploadUtil {

    @Value("${caremate.upload.base-path:/tmp/caremate-uploads}")
    private String basePath;

    /**
     * @param file 업로드 파일
     * @param path 논리 경로(예: "orders/2026/06/before")
     * @return 접근 가능한 URL(스텁 단계에서는 로컬 경로 문자열)
     */
    public String upload(MultipartFile file, String path) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "업로드 파일이 비어 있습니다.");
        }
        try {
            Path dir = Paths.get(basePath, path);
            Files.createDirectories(dir);
            String ext = extractExt(file.getOriginalFilename());
            String filename = UUID.randomUUID() + (ext.isEmpty() ? "" : "." + ext);
            Path target = dir.resolve(filename);
            file.transferTo(target.toFile());
            return target.toString();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "파일 업로드에 실패했습니다: " + e.getMessage());
        }
    }

    private String extractExt(String name) {
        if (name == null) return "";
        int idx = name.lastIndexOf('.');
        return (idx < 0 || idx == name.length() - 1) ? "" : name.substring(idx + 1);
    }
}
