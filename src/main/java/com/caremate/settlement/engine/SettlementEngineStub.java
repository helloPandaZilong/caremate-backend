package com.caremate.settlement.engine;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 정산 엔진 Stub 구현체 — 5번 담당자 실제 구현 완성 전까지 사용
 * 5번 실제 구현체 완성 시 @Primary 제거 또는 이 클래스 삭제
 */
@Slf4j
@Primary
@Component
public class SettlementEngineStub implements SettlementEngine {

    @Override
    public SettlementResult execute(Long orderId) {
        log.info("[SettlementEngineStub] orderId={} — 더미 결과 반환 (5번 실제 구현 전)", orderId);

        return SettlementResult.builder()
                .claimResults(List.of())
                .totalExpectedRefundAmount(0)
                .success(true)
                .build();
    }
}
