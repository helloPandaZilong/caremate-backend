package com.caremate.audit.support;

import com.caremate.audit.service.IntegrityService;
import com.caremate.payment.service.port.PaymentIntegrityRecorder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * PaymentIntegrityRecorder 포트의 audit 모듈 구현체.
 *
 * IntegrityService.registerPayment 에 위임하여 결제 무결성 기준선을 MongoDB에 기록한다.
 * 기록 실패(예: 일시적 MongoDB 오류)가 결제 트랜잭션에 영향을 주지 않도록 예외를 삼키고
 * 로그만 남긴다. 누락분은 관리자 '전체 스캔'으로 복구할 수 있다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentIntegrityRecorderAdapter implements PaymentIntegrityRecorder {

    private final IntegrityService integrityService;

    @Override
    public void record(Long paymentId) {
        try {
            integrityService.registerPayment(paymentId);
            log.info("[Integrity] 결제 무결성 기준선 등록 완료 paymentId={}", paymentId);
        } catch (Exception e) {
            log.warn("[Integrity] 결제 무결성 기준선 등록 실패 paymentId={}: {}", paymentId, e.getMessage());
        }
    }
}
