package com.caremate.payment.service.port;

/**
 * 결제 무결성 기준선 기록 포트.
 *
 * 결제 승인 직후 결제 불변 필드의 SHA-256 기준 해시를 감사 저장소(MongoDB
 * payment_integrity_logs)에 기록하기 위한 진입점이다. 구현(adapter)은 audit 모듈에 있으며,
 * payment 모듈이 audit 구현에 직접 의존하지 않도록 이 포트를 통해 위임한다.
 *
 * 기록 실패가 결제 흐름을 깨뜨리면 안 되므로, 구현체는 예외를 삼키고 로그만 남기는
 * 베스트에포트(best-effort) 방식으로 동작해야 한다.
 */
public interface PaymentIntegrityRecorder {

    /**
     * 해당 결제의 무결성 기준선을 기록/갱신한다. 실패해도 예외를 던지지 않는다.
     *
     * @param paymentId 대상 결제 ID
     */
    void record(Long paymentId);
}
