package com.caremate.global.constant;

/**
 * 플랫폼 공통 정책 상수.
 *
 * 수수료율은 전 수리점 공통 고정값(10%)이다. 개별 수리점별 수수료율은 사용하지 않으며,
 * 대시보드·수수료 청구·정산 통계 등 수수료가 필요한 모든 지점은 이 상수를 단일 소스로 참조한다.
 */
public final class PlatformPolicy {

    private PlatformPolicy() {}

    /** 플랫폼 고정 수수료율(%). 전 수리점 공통 적용. */
    public static final int FEE_RATE_PERCENT = 10;

    /** 총 결제/정산 금액(gross)에 고정 수수료율을 적용한 플랫폼 수익(수수료)을 반환한다. */
    public static long applyFee(long grossAmount) {
        return grossAmount * FEE_RATE_PERCENT / 100;
    }
}
