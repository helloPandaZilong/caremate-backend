package com.caremate.order.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.global.service.S3UploadService;
import com.caremate.order.entity.OrderImage;
import com.caremate.order.repository.OrderImageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shop/orders/{orderId}/images")
@PreAuthorize("hasAnyRole('REPAIR_SHOP', 'ADMIN')")
@RequiredArgsConstructor
public class ShopImageController {

    private final S3UploadService s3UploadService;
    private final OrderImageRepository orderImageRepository;

    /**
     * 수리 사진 업로드
     * POST /api/shop/orders/{orderId}/images?type=BEFORE_REPAIR|AFTER_REPAIR
     */
    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> uploadImage(
            @PathVariable Long orderId,
            @RequestParam("type") OrderImage.ImageType type,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal Long memberId
    ) {
        String folder = "order-images/" + orderId + "/" + type.name().toLowerCase();
        String key = s3UploadService.upload(file, folder);

        OrderImage saved = orderImageRepository.save(OrderImage.builder()
                .repairOrderId(orderId)
                .imageType(type)
                .imageKey(key)
                .build());

        String presignedUrl = s3UploadService.generatePresignedUrl(key);
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "id", saved.getId(),
                "imageUrl", presignedUrl
        )));
    }

    /**
     * 수리 사진 목록 조회
     * GET /api/shop/orders/{orderId}/images
     * { beforeRepair: [{id, url}], afterRepair: [{id, url}] }
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getImages(
            @PathVariable Long orderId
    ) {
        var images = orderImageRepository.findByRepairOrderId(orderId);

        List<Map<String, Object>> before = images.stream()
                .filter(i -> i.getImageType() == OrderImage.ImageType.BEFORE_REPAIR)
                .filter(i -> i.getImageKey().startsWith("order-images/")) // 수리점 직접 업로드만
                .map(i -> Map.<String, Object>of(
                        "id", i.getId(),
                        "url", s3UploadService.generatePresignedUrl(i.getImageKey())))
                .toList();

        List<Map<String, Object>> after = images.stream()
                .filter(i -> i.getImageType() == OrderImage.ImageType.AFTER_REPAIR)
                .filter(i -> i.getImageKey().startsWith("order-images/")) // 수리점 직접 업로드만
                .map(i -> Map.<String, Object>of(
                        "id", i.getId(),
                        "url", s3UploadService.generatePresignedUrl(i.getImageKey())))
                .toList();

        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "beforeRepair", before,
                "afterRepair", after
        )));
    }

    /**
     * 수리 사진 삭제
     * DELETE /api/shop/orders/{orderId}/images/{imageId}
     */
    @DeleteMapping("/{imageId}")
    public ResponseEntity<ApiResponse<Void>> deleteImage(
            @PathVariable Long orderId,
            @PathVariable Long imageId
    ) {
        orderImageRepository.deleteById(imageId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
