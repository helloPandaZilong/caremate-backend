package com.caremate.batch.service;

import com.caremate.batch.dto.MonthlySettlementResponse;
import com.caremate.batch.dto.ShopSettlementOrderItemResponse;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.repository.RepairShopRepository;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayOutputStream;
import java.util.List;

/**
 * 수리점 정산 화면 — "화면에 보이는 리포트 그대로" PDF 다운로드.
 *
 * claim 도메인(ClaimPackageGeneratorImpl)과 동일한 방식(Thymeleaf → openhtmltopdf)을 재사용한다.
 * 프론트 SettlementPage.jsx가 실시간으로 계산해서 보여주는 값(플랫폼 수수료 10% 등, monthly_settlements
 * 테이블에는 없는 화면 전용 계산값)까지 서버에서 동일하게 재계산해서 PDF에 그대로 반영한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MonthlySettlementPdfService {

    private static final double FEE_RATE = 0.1;

    private final TemplateEngine templateEngine;
    private final MonthlySettlementDetailService monthlySettlementDetailService;
    private final MonthlySettlementOrderDetailService monthlySettlementOrderDetailService;
    private final RepairShopRepository repairShopRepository;

    @Transactional(readOnly = true)
    public byte[] generatePdf(Long memberId, String settlementMonth) {

        // 1. 화면과 동일한 데이터 소스 재사용 — 정산 요약 + 건별 내역
        MonthlySettlementResponse detail =
                monthlySettlementDetailService.getSettlementDetail(memberId, settlementMonth);
        List<ShopSettlementOrderItemResponse> orders =
                monthlySettlementOrderDetailService.getSettlementOrders(memberId, settlementMonth);

        RepairShop shop = repairShopRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 2. 수수료 계산 — SettlementsPage.jsx / SettlementPage.jsx 의 FE 계산(gross * 0.1)과 동일 규칙.
        //    서버 저장값이 아닌 화면 표시 전용 참고값임을 PDF 하단에도 명시한다.
        long gross = detail.getTotalPaymentAmount();
        long fee = Math.round(gross * FEE_RATE);
        long net = gross - fee;

        try {
            String html = renderHtml(shop.getShopName(), detail, orders, fee, net);
            return htmlToPdf(html);
        } catch (Exception e) {
            log.error("[정산 PDF 생성 실패] memberId={}, settlementMonth={}", memberId, settlementMonth, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "정산 PDF 생성 실패: " + e.getMessage());
        }
    }

    private String renderHtml(String shopName, MonthlySettlementResponse detail,
                               List<ShopSettlementOrderItemResponse> orders, long fee, long net) {
        Context ctx = new Context();
        ctx.setVariable("shopName", shopName);
        ctx.setVariable("settlementMonth", detail.getSettlementMonth());
        ctx.setVariable("totalPaymentAmount", detail.getTotalPaymentAmount());
        ctx.setVariable("orderCount", detail.getOrderCount());
        ctx.setVariable("totalExpectedRefundAmount", detail.getTotalExpectedRefundAmount());
        ctx.setVariable("fee", fee);
        ctx.setVariable("net", net);
        ctx.setVariable("orders", orders);
        return templateEngine.process("settlement/settlement-report", ctx);
    }

    /** HTML → PDF (openhtmltopdf), 한글 폰트(나눔고딕) 등록 — ClaimPackageGeneratorImpl과 동일 패턴 */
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
}
