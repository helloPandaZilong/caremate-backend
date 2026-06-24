package com.caremate.claim.service;

/**
 * 제출 패키지 파일(PDF/zip) 생성 + S3 업로드를 추상화한 포트.
 *
 * 패키지 산출물 포맷(PDF 단일 vs zip)과 생성 라이브러리는 "착수 전 확정" 항목.
 * 라이브러리가 정해지면 구현체만 갈아끼움.
 * 구현 후보: PDF는 OpenPDF/iText/PDFBox, zip은 java.util.zip, 업로드는 글로벌 FileUploadUtil.
 */
public interface ClaimPackageGenerator {

    /** 리포트 + 영수증을 묶어 패키지를 만들고 S3에 업로드한 뒤 URL 반환 */
    String generateAndUpload(PackageInput input);

    record PackageInput(
            Long repairOrderId,
            String orderNo,
            String customerName,
            int partsCost,
            int laborCost,
            int totalRepairCost,
            String troubleDescription,
            String pgReceiptUrl,
            int totalPaidAmount
    ) {}
}
