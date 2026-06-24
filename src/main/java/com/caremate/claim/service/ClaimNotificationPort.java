package com.caremate.claim.service;

/**
 * 청구 결과 알림 포트 (notification 도메인 연동).
 *
 * <p>기획서 14.3:
 * <ul>
 *   <li>CLAIM_DISPATCH_SUCCESS → 고객. 패키지 생성·제출 사이트 안내 완료</li>
 *   <li>CLAIM_DISPATCH_FAILED → 고객 + 관리자. 생성 실패/지연 안내</li>
 * </ul>
 * </p>
 *
 * <p><b>구현 주의</b>: 실패 알림은 트랜잭션이 롤백되어도 발송되어야 한다.
 * 구현체에서 @Transactional(propagation = REQUIRES_NEW) 또는 트랜잭션 외부 발송으로 처리할 것.
 * (현재 ClaimPackageService 는 예외를 다시 던져 호출자 트랜잭션을 롤백하므로,
 *  같은 트랜잭션에서 알림을 INSERT 하면 알림도 롤백된다.)</p>
 */
public interface ClaimNotificationPort {

    void notifyDispatchSuccess(Long customerId, Long repairOrderId);

    /** 고객 + 관리자에게 발송 */
    void notifyDispatchFailed(Long customerId, Long repairOrderId, String reason);
}