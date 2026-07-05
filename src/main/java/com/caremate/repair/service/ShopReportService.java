package com.caremate.repair.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.service.S3UploadService;
import com.caremate.member.repository.MemberRepository;
import com.caremate.notification.event.ReportModifiedEvent;
import com.caremate.order.entity.OrderImage;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.OrderStatusHistory;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.event.OrderStatusChangedEvent;
import com.caremate.order.repository.OrderImageRepository;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.repair.dto.GetReportResponse;
import com.caremate.repair.dto.SaveReportRequest;
import com.caremate.repair.entity.RepairReport;
import com.caremate.repair.repository.RepairReportRepository;
import com.caremate.order.repository.OrderStatusHistoryRepository;
import org.springframework.context.ApplicationEventPublisher;
import com.openhtmltopdf.extend.FSSupplier;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShopReportService {

    private final RepairReportRepository repairReportRepository;
    private final RepairOrderRepository  repairOrderRepository;
    private final OrderImageRepository   orderImageRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final MemberRepository       memberRepository;
    private final S3UploadService        s3UploadService;
    private final TemplateEngine         templateEngine;
    private final ApplicationEventPublisher eventPublisher;

    /** 결제 완료 이후 상태 — 리포트 수정 불가 */
    private static final java.util.Set<OrderStatus> PAYMENT_LOCKED = java.util.EnumSet.of(
            OrderStatus.PAYMENT_COMPLETED,
            OrderStatus.CLAIM_REQUESTED,
            OrderStatus.CLAIM_COMPLETED,
            OrderStatus.RECEIPT_UPLOADED
    );

    // ── 저장 (upsert) ──────────────────────────────────────────

    @Transactional
    public void saveReport(Long orderId, SaveReportRequest req) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "접수 건 없음: " + orderId));

        // 결제 완료 이후 → 수정 불가
        if (PAYMENT_LOCKED.contains(order.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "결제 완료 후에는 리포트를 수정할 수 없습니다.");
        }

        boolean isModification = order.getStatus() == OrderStatus.REPAIR_DONE;
        boolean isFirstReport = order.getStatus() == OrderStatus.IN_REPAIR;

        RepairReport report = repairReportRepository.findByRepairOrderId(orderId)
                .map(existing -> {
                    existing.update(
                            req.getTroubleDescription(),
                            req.getRepairRows(),
                            req.getPartsCost(),
                            req.getLaborCost(),
                            req.getTotalRepairCost(),
                            req.getRepairResult(),
                            req.getWarranty(),
                            req.getRemarks()
                    );
                    return existing;
                })
                .orElseGet(() -> RepairReport.builder()
                        .repairOrderId(orderId)
                        .troubleDescription(req.getTroubleDescription())
                        .repairRows(req.getRepairRows())
                        .partsCost(req.getPartsCost())
                        .laborCost(req.getLaborCost())
                        .totalRepairCost(req.getTotalRepairCost())
                        .repairResult(req.getRepairResult())
                        .warranty(req.getWarranty())
                        .remarks(req.getRemarks())
                        .createdAt(LocalDateTime.now())
                        .updatedAt(LocalDateTime.now())
                        .build());

        repairReportRepository.save(report);
        log.info("[ShopReportService] 리포트 저장 완료. orderId={}, isModification={}", orderId, isModification);

        if (isFirstReport) {
            OrderStatus previous = order.getStatus();

            order.setStatus(OrderStatus.REPAIR_DONE);
            order.setUpdatedAt(LocalDateTime.now());
            repairOrderRepository.save(order);

            orderStatusHistoryRepository.save(OrderStatusHistory.builder()
                    .repairOrderId(order.getId())
                    .previousStatus(previous)
                    .changedStatus(OrderStatus.REPAIR_DONE)
                    .changedBy(null)
                    .note("수리 리포트 작성 완료")
                    .build());

            eventPublisher.publishEvent(new OrderStatusChangedEvent(
                    this,
                    order.getId(),
                    order.getMemberId(),
                    previous,
                    OrderStatus.REPAIR_DONE,
                    "수리 리포트 작성 완료"
            ));
        }

        // REPAIR_DONE 이후 수정 → 고객에게 재알림
        if (isModification) {
            eventPublisher.publishEvent(new ReportModifiedEvent(
                    order.getMemberId(),
                    orderId,
                    order.getOrderNo(),
                    req.getTotalRepairCost()
            ));
        }
    }

    // ── 리포트 조회 ────────────────────────────────────────────

    @Transactional(readOnly = true)
    public GetReportResponse getReport(Long orderId) {
        return repairReportRepository.findByRepairOrderId(orderId)
                .map(r -> new GetReportResponse(
                        r.getId(),
                        r.getTroubleDescription(),
                        r.getRepairRows(),
                        r.getPartsCost(),
                        r.getLaborCost(),
                        r.getTotalRepairCost(),
                        r.getRepairResult(),
                        r.getWarranty(),
                        r.getRemarks()
                ))
                .orElse(null);
    }

    // ── PDF 생성 ───────────────────────────────────────────────

    @Transactional(readOnly = true)
    public byte[] generatePdf(Long orderId) {
        RepairOrder order = repairOrderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "접수 건 없음: " + orderId));

        RepairReport report = repairReportRepository.findByRepairOrderId(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "리포트가 아직 저장되지 않았습니다."));

        String customerName = memberRepository.findById(order.getMemberId())
                .map(m -> m.getName())
                .orElse("고객#" + order.getMemberId());

        // 이미지 S3 key → base64
        List<OrderImage> images = orderImageRepository.findByRepairOrderId(orderId);
        List<String> beforeBase64 = toBase64List(images, OrderImage.ImageType.BEFORE_REPAIR);
        List<String> afterBase64  = toBase64List(images, OrderImage.ImageType.AFTER_REPAIR);

        // Thymeleaf 렌더링
        Context ctx = new Context();
        ctx.setVariable("orderNo",            order.getOrderNo());
        ctx.setVariable("customerName",       customerName);
        ctx.setVariable("troubleDescription", report.getTroubleDescription());
        ctx.setVariable("repairRows",         report.getRepairRows());
        ctx.setVariable("partsCost",          report.getPartsCost());
        ctx.setVariable("laborCost",          report.getLaborCost());
        ctx.setVariable("totalRepairCost",    report.getTotalRepairCost());
        ctx.setVariable("repairResult",       resolveRepairResultLabel(report.getRepairResult()));
        ctx.setVariable("warranty",           report.getWarranty());
        ctx.setVariable("remarks",            report.getRemarks());
        ctx.setVariable("beforeImages",       beforeBase64);
        ctx.setVariable("afterImages",        afterBase64);

        String html = templateEngine.process("report/repair-report-full", ctx);

        // HTML → PDF
        return renderPdf(html);
    }

    // ── 내부 유틸 ──────────────────────────────────────────────

    private List<String> toBase64List(List<OrderImage> images, OrderImage.ImageType type) {
        return images.stream()
                .filter(i -> i.getImageType() == type)
                .filter(i -> i.getImageKey().startsWith("order-images/")) // 수리점 직접 업로드만 포함
                .map(i -> s3UploadService.downloadAsBase64(i.getImageKey()))
                .filter(b64 -> b64 != null)
                .collect(Collectors.toList());
    }

    private String resolveRepairResultLabel(String repairResult) {
        if (repairResult == null) return "-";
        return switch (repairResult) {
            case "success" -> "정상 완료";
            case "partial" -> "부분 완료";
            case "fail"    -> "수리 불가";
            default        -> repairResult;
        };
    }

    private byte[] renderPdf(String html) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();

            // 한글 폰트 등록 (NanumGothic.ttf → src/main/resources/fonts/ 에 위치)
            InputStream fontCheck = getClass().getResourceAsStream("/fonts/NanumGothic.ttf");
            if (fontCheck != null) {
                fontCheck.close();
                builder.useFont(() -> getClass().getResourceAsStream("/fonts/NanumGothic.ttf"), "NanumGothic");
                log.info("[PDF] NanumGothic 폰트 로드 성공");
            } else {
                log.warn("[PDF] NanumGothic.ttf 없음 — src/main/resources/fonts/ 에 폰트 파일을 추가해주세요");
            }

            builder.withHtmlContent(html, null);
            builder.toStream(baos);
            builder.run();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("[ShopReportService] PDF 생성 실패: {}", e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "PDF 생성에 실패했습니다.");
        }
    }
}
