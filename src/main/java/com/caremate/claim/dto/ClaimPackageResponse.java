package com.caremate.claim.dto;

import com.caremate.claim.entity.ClaimPackage;
import lombok.Builder;
import lombok.Getter;

/**
 * 기능 B(결제 후 조회 - 보험 청구용 제출 패키지 조회/다운로드)
 *
 * 제출 패키지 조회/다운로드 응답.
 * GET /api/customer/insurance-claims/{claimId}/package 에서 사용.
 */
@Getter
@Builder
public class ClaimPackageResponse {

    private final Long repairOrderId;
    private final String packageUrl;   // S3 PDF/zip URL
    private final String generatedAt;  // 생성 일시(ISO 문자열)

    public static ClaimPackageResponse from(ClaimPackage pkg) {
        return ClaimPackageResponse.builder()
                .repairOrderId(pkg.getRepairOrderId())
                .packageUrl(pkg.getPackageUrl())
                .generatedAt(pkg.getGeneratedAt().toString())
                .build();
    }
}