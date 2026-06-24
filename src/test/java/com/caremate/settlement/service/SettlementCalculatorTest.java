package com.caremate.settlement.service;

import com.caremate.settlement.dto.InsuranceSnapshotItem;
import com.caremate.settlement.dto.SettlementResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 정산 계산기 단위 테스트.
 * DB 없이 순수 계산만 검증하므로 빠르고, 기획서 9.4 예시를 그대로 못박는다.
 */
class SettlementCalculatorTest {

    private final SettlementCalculator calculator = new SettlementCalculator();

    /** 누적 0(첫 청구) 가정 */
    private final SettlementCalculator.AnnualAccumulatorLookup zeroAcc =
            policyId -> new SettlementCalculator.AnnualAccumulator(0, 0L);

    private InsuranceSnapshotItem kt() {
        InsuranceSnapshotItem i = new InsuranceSnapshotItem();
        i.setPolicyId(10L);
        i.setProviderType("TELECOM");
        i.setProviderName("KT");
        i.setCoveragePerIncident(700_000L);
        i.setAnnualLimit(700_000L);
        i.setAnnualClaimLimit(2);
        i.setSelfPayType("RATE");
        i.setSelfPayRate(new BigDecimal("25.00"));
        i.setMinSelfPayAmount(30_000L);
        return i;
    }

    private InsuranceSnapshotItem hana() {
        InsuranceSnapshotItem i = new InsuranceSnapshotItem();
        i.setPolicyId(21L);
        i.setProviderType("CARD");
        i.setProviderName("하나카드");
        i.setCoveragePerIncident(100_000L);
        i.setAnnualLimit(100_000L);
        i.setAnnualClaimLimit(1);
        i.setSelfPayType("FIXED");
        i.setSelfPayAmount(30_000L);
        return i;
    }

    @Test
    @DisplayName("기획서 9.4 예시: KT + 하나카드, 700,000원 → 환급 595,000")
    void chain_telecom_then_card() {
        List<SettlementResult> results =
                calculator.calculate(List.of(hana(), kt()), 700_000L, zeroAcc); // 일부러 순서 섞음

        // 통신사 우선 정렬 검증
        assertThat(results).hasSize(2);
        assertThat(results.get(0).getProviderType()).isEqualTo("TELECOM");
        assertThat(results.get(0).getClaimOrder()).isEqualTo(1);
        assertThat(results.get(1).getProviderType()).isEqualTo("CARD");
        assertThat(results.get(1).getClaimOrder()).isEqualTo(2);

        // 1단계 KT: 부담 MAX(175,000, 30,000)=175,000 → 환급 525,000
        assertThat(results.get(0).getSelfPayAmount()).isEqualTo(175_000);
        assertThat(results.get(0).getExpectedAmount()).isEqualTo(525_000);

        // 2단계 하나: base 175,000 → 환급 MIN(175,000,100,000)-30,000 = 70,000
        assertThat(results.get(1).getBaseAmount()).isEqualTo(175_000);
        assertThat(results.get(1).getExpectedAmount()).isEqualTo(70_000);

        long total = results.stream().mapToLong(SettlementResult::getExpectedAmount).sum();
        assertThat(total).isEqualTo(595_000);
    }

    @Test
    @DisplayName("[예외] 카드사 단독: claim_order=1, base=total")
    void card_only() {
        List<SettlementResult> results =
                calculator.calculate(List.of(hana()), 700_000L, zeroAcc);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getClaimOrder()).isEqualTo(1);
        assertThat(results.get(0).getBaseAmount()).isEqualTo(700_000);
        // MIN(700,000, 100,000) - 30,000 = 70,000
        assertThat(results.get(0).getExpectedAmount()).isEqualTo(70_000);
    }

    @Test
    @DisplayName("연간 누적 한도 제약: 남은 한도까지만 환급")
    void annual_limit_cap() {
        // KT 연간한도 700,000 중 이미 600,000 사용 → 남은 100,000 까지만
        SettlementCalculator.AnnualAccumulatorLookup used =
                policyId -> new SettlementCalculator.AnnualAccumulator(1, 600_000L);

        List<SettlementResult> results =
                calculator.calculate(List.of(kt()), 700_000L, used);

        // 원래 환급 525,000 이지만 남은 한도 100,000 으로 제한
        assertThat(results.get(0).getExpectedAmount()).isEqualTo(100_000);
    }

    @Test
    @DisplayName("연간 청구 횟수 초과 시 환급 0")
    void annual_claim_count_exceeded() {
        // KT 연간 청구 한도 2회, 이미 2회 사용
        SettlementCalculator.AnnualAccumulatorLookup maxed =
                policyId -> new SettlementCalculator.AnnualAccumulator(2, 0L);

        List<SettlementResult> results =
                calculator.calculate(List.of(kt()), 700_000L, maxed);

        assertThat(results.get(0).getExpectedAmount()).isZero();
    }
}