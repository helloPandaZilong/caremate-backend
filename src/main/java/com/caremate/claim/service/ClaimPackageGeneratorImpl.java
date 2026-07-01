package com.caremate.claim.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 기능 B(조회·청구)
 *
 * ClaimPackageGenerator 구현체.
 *
 * <p>흐름: Thymeleaf(HTML 렌더) → openhtmltopdf(HTML→PDF) → zip(PDF 2개 묶기).
 * S3·디스크에 저장하지 않고 zip 바이트를 그대로 반환한다.</p>
 *
 * <p>필요 의존성(pom.xml):
 * - org.thymeleaf:thymeleaf
 * - com.openhtmltopdf:openhtmltopdf-pdfbox
 * 템플릿 위치: src/main/resources/templates/claim/repair-record.html, payment-receipt.html</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ClaimPackageGeneratorImpl implements ClaimPackageGenerator {

    private final TemplateEngine templateEngine;

    @Override
    public byte[] generateZip(PackageInput input) {
        try {
            // 1) 수리내역서 PDF
            byte[] recordPdf = htmlToPdf(renderHtml("claim/repair-record", input));
            // 2) 결제영수증 PDF
            byte[] receiptPdf = htmlToPdf(renderHtml("claim/payment-receipt", input));

            // 3) 두 PDF를 zip으로 묶기
            ByteArrayOutputStream zipOut = new ByteArrayOutputStream();
            try (ZipOutputStream zip = new ZipOutputStream(zipOut)) {
                addEntry(zip, "수리내역서_" + input.orderNo() + ".pdf", recordPdf);
                addEntry(zip, "결제영수증_" + input.orderNo() + ".pdf", receiptPdf);
            }
            return zipOut.toByteArray();

        } catch (Exception e) {
            log.error("청구 패키지 생성 실패: orderId={}", input.repairOrderId(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "청구 패키지 생성 실패: " + e.getMessage());
        }
    }

    /** Thymeleaf로 HTML 문자열 렌더 */
    private String renderHtml(String template, PackageInput input) {
        Context ctx = new Context();
        // 주문
        ctx.setVariable("orderNo", input.orderNo());
        ctx.setVariable("reservedVisitAt", input.reservedVisitAt());
        // 고객
        ctx.setVariable("customerName", input.customerName());
        ctx.setVariable("customerPhone", input.customerPhone());
        // 수리점
        ctx.setVariable("shopName", input.shopName());
        ctx.setVariable("businessNumber", input.businessNumber());
        ctx.setVariable("shopAddress", input.shopAddress());
        ctx.setVariable("shopPhone", input.shopPhone());
        // 리포트
        ctx.setVariable("partsCost", input.partsCost());
        ctx.setVariable("laborCost", input.laborCost());
        ctx.setVariable("totalRepairCost", input.totalRepairCost());
        ctx.setVariable("troubleDescription", input.troubleDescription());
        ctx.setVariable("reportCreatedAt", input.reportCreatedAt());
        ctx.setVariable("repairRows", input.repairRows());   // 수리 항목 상세
        // 결제
        ctx.setVariable("pgReceiptNo", input.pgReceiptNo());
        ctx.setVariable("totalPaidAmount", input.totalPaidAmount());
        ctx.setVariable("paymentMethod", input.paymentMethod());
        ctx.setVariable("paidAt", input.paidAt());

        return templateEngine.process(template, ctx);
    }

    /** HTML → PDF (openhtmltopdf), 한글 폰트(나눔고딕) 등록 */
    private byte[] htmlToPdf(String html) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfRendererBuilder builder = new PdfRendererBuilder();
        builder.useFastMode();
        // 한글 폰트 등록 — CSS의 font-family:'NanumGothic' 와 매칭
        builder.useFont(
                () -> getClass().getResourceAsStream("/fonts/NanumGothic.ttf"),
                "NanumGothic");
        builder.withHtmlContent(html, null);
        builder.toStream(out);
        builder.run();
        return out.toByteArray();
    }

    private void addEntry(ZipOutputStream zip, String name, byte[] data) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(data);
        zip.closeEntry();
    }
}