package com.caremate.global.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class S3UploadService {

    private final S3Client s3Client;

    @Value("${spring.cloud.aws.s3.bucket}")
    private String bucket;

    @Value("${spring.cloud.aws.region.static}")
    private String region;

    @Value("${spring.cloud.aws.credentials.access-key}")
    private String accessKey;

    @Value("${spring.cloud.aws.credentials.secret-key}")
    private String secretKey;

    /**
     * 이미지 파일을 S3에 업로드하고 S3 object key 반환.
     * URL이 아닌 key를 저장해 두고, 조회 시 presigned URL을 생성한다.
     */
    public String upload(MultipartFile file, String folder) {
        validateImageFile(file);

        String ext = extractExtension(file.getOriginalFilename());
        String key = folder + "/" + UUID.randomUUID() + "." + ext;

        try {
            PutObjectRequest req = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(file.getContentType())
                    .contentLength(file.getSize())
                    .build();

            s3Client.putObject(req, RequestBody.fromBytes(file.getBytes()));
            log.info("[S3] 업로드 완료: {}", key);
            return key;

        } catch (IOException e) {
            log.error("[S3] 업로드 실패: {}", e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "파일 업로드에 실패했습니다.");
        }
    }

    /**
     * S3 key로 presigned GET URL 생성 (1시간 유효).
     */
    public String generatePresignedUrl(String key) {
        try (S3Presigner presigner = S3Presigner.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)))
                .build()) {

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofHours(1))
                    .getObjectRequest(GetObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .build())
                    .build();

            String url = presigner.presignGetObject(presignRequest).url().toString();
            log.debug("[S3] presigned URL 생성: {}", key);
            return url;
        }
    }

    /**
     * S3 key로 객체를 다운로드해 base64 문자열로 반환. PDF 이미지 임베딩용.
     */
    public String downloadAsBase64(String key) {
        try {
            byte[] bytes = s3Client.getObjectAsBytes(
                    GetObjectRequest.builder().bucket(bucket).key(key).build()
            ).asByteArray();
            return Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            log.warn("[S3] 이미지 다운로드 실패 (key={}): {}", key, e.getMessage());
            return null;
        }
    }

    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "파일이 비어있습니다.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "이미지 파일만 업로드 가능합니다.");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "파일 크기는 10MB 이하여야 합니다.");
        }
    }

    private String extractExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "jpg";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}
