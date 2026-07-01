package com.caremate.claim.service;

import com.caremate.claim.service.port.RepairOrderClaimPort;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 기능 C(청구하기(제출 패키지(zip) 다운로드)).
 *
 * S3에 올리지 않음.
 * 수리내역서·결제영수증을 Thymeleaf로 HTML 렌더 →
 * openhtmltopdf로 PDF 2개 변환 →
 * java.util.zip으로 묶어 "zip 바이트"를 그대로 반환.
 *
 * 컨트롤러가 이 바이트를 HTTP 응답으로 흘려보내면 브라우저가 즉시 다운로드.
 *
 * 보관하지 않으므로 언제 호출해도 같은 데이터로 다시 만들 수 있음(무한 재다운로드).
 */
public interface ClaimPackageGenerator {

    /**
     * 수리내역서+결제영수증을 묶은 zip 바이트 생성.
     * @return zip 파일의 바이트 (저장하지 않고 즉석 반환)
     */
    byte[] generateZip(PackageInput input);

    /** 패키지 생성에 필요한 입력 (주문 단위, 모든 보험사 공통 서류) */
    record PackageInput(
            // 주문
            Long repairOrderId,
            String orderNo,
            LocalDateTime reservedVisitAt,  // 방문 일시
            // 고객
            String customerName,            // 실제 이름
            String customerPhone,           // 연락처
            // 수리점
            String shopName,                // 상호
            String businessNumber,          // 사업자번호
            String shopAddress,             // 주소
            String shopPhone,               // 연락처
            // 리포트
            int partsCost,
            int laborCost,
            int totalRepairCost,
            String troubleDescription,
            LocalDateTime reportCreatedAt,  // 수리 완료일
            List<RepairOrderClaimPort.RepairRow> repairRows,   // 수리 항목 상세
            // 결제
            String pgReceiptNo,             // 결제영수증 번호(URL)
            int totalPaidAmount,
            String paymentMethod,           // 결제 수단
            LocalDateTime paidAt            // 결제 일시
    ) {}
}