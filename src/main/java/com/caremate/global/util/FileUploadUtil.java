package com.caremate.global.util;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.service.S3UploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * 파일 업로드 유틸 — S3UploadService 위임 래퍼.
 * upload(file, folder) → S3 object key 반환 (presigned URL은 조회 시 생성).
 */
@Component
@RequiredArgsConstructor
public class FileUploadUtil {

    private final S3UploadService s3UploadService;

    /**
     * @param file   업로드 파일
     * @param folder 논리 경로 (예: "orders/2026/06/1007/before")
     * @return S3 object key
     */
    public String upload(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "업로드 파일이 비어 있습니다.");
        }
        return s3UploadService.upload(file, folder);
    }
}
