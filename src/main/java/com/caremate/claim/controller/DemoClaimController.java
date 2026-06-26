package com.caremate.claim.controller;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * [시연 전용] 청구 패키지 다운로드 임시 API.
 *
 * <p>DB·정산 로직을 전혀 거치지 않고, 미리 만들어둔 더미 HTML 2종을
 * PDF로 변환해 zip 으로 묶어 내려준다. 발표 시연에서 "청구하기 → zip 다운로드"
 * 흐름만 보여주기 위한 가짜 엔드포인트다.</p>
 *
 * <p>필요 리소스:
 *  - src/main/resources/templates/demo/test-repair-report.html
 *  - src/main/resources/templates/demo/test-payment-receipt.html
 *  - src/main/resources/fonts/NanumGothic.ttf
 * 의존성: openhtmltopdf-pdfbox (이미 pom 에 있음)</p>
 *
 * <p>호출: GET /api/demo/claim-package  → application/zip 다운로드</p>
 */
@RestController
public class DemoClaimController {

    @GetMapping("/api/demo/claim-package")
    public ResponseEntity<Resource> downloadDemoPackage() throws Exception {
        // 1) 더미 HTML 2종을 각각 PDF 로 변환
        byte[] reportPdf  = htmlToPdf(readTemplate("templates/demo/test-repair-report.html"));
        byte[] receiptPdf = htmlToPdf(readTemplate("templates/demo/test-payment-receipt.html"));

        // 2) zip 으로 묶기
        ByteArrayOutputStream zipOut = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(zipOut)) {
            addEntry(zip, "수리내역서.pdf", reportPdf);
            addEntry(zip, "결제영수증.pdf", receiptPdf);
        }

        // 3) 다운로드 응답
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/zip"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("청구패키지_demo.zip", StandardCharsets.UTF_8)
                .build());

        return ResponseEntity.ok()
                .headers(headers)
                .body(new ByteArrayResource(zipOut.toByteArray()));
    }

    /** classpath 의 HTML 템플릿을 문자열로 읽기 */
    private String readTemplate(String path) throws Exception {
        ClassPathResource res = new ClassPathResource(path);
        try (InputStream is = res.getInputStream()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** HTML → PDF (한글 폰트 등록) */
    private byte[] htmlToPdf(String html) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfRendererBuilder builder = new PdfRendererBuilder();
        builder.useFastMode();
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
