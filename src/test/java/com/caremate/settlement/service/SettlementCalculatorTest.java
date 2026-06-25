package com.caremate.settlement.service;

import com.caremate.settlement.dto.CalculationResult;
import com.caremate.settlement.dto.InsuranceSnapshotItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 기능 A — SettlementCalculator 단위 테스트.
 *
 * DB를 건드리지 않는 순수 계산 로직이므로 스프링 없이 new 로 테스트한다.
 * 누적값(AnnualAccumulator)은 람다로 주입한다.
 *
 * 보험 설정(시드 기준):
 *  - 통신사(KT): 최대한도 80만, RATE 25%, 최소자부담 3만, 연한도 80만, 연횟수 3
 *  - 카드사:     최대한도 10만, FIXED 3만,            연한도 10만, 연횟수 2</p>
 */
class SettlementCalculatorTest {

    private final SettlementCalculator calculator = new SettlementCalculator();

    // 누적 0 (한도 여유 충분) 기본 람다
    private final SettlementCalculator.AnnualAccumulatorLookup zeroAcc =
            policyId -> new SettlementCalculator.AnnualAccumulator(0, 0);

    // ── 테스트용 보험 아이템 팩토리 ───────────────────────────────
    private InsuranceSnapshotItem telecom() {
        InsuranceSnapshotItem i = new InsuranceSnapshotItem();
        i.setPolicyId(1L);
        i.setProviderType("TELECOM");
        i.setProviderName("KT");
        i.setCoveragePerIncident(800000);
        i.setAnnualLimit(800000);
        i.setAnnualClaimLimit(3);
        i.setSelfPayType("RATE");
        i.setSelfPayRate(new BigDecimal("25.00"));
        i.setMinSelfPayAmount(30000);
        i.setClaimChannelType("WEBSITE");
        i.setClaimChannelValue("https://www.ktphoneins.com");
        return i;
    }

    private InsuranceSnapshotItem card() {
        InsuranceSnapshotItem i = new InsuranceSnapshotItem();
        i.setPolicyId(2L);
        i.setProviderType("CARD");
        i.setProviderName("현대카드");
        i.setCoveragePerIncident(100000);   // 10만 (수정된 값)
        i.setAnnualLimit(100000);
        i.setAnnualClaimLimit(2);
        i.setSelfPayType("FIXED");
        i.setSelfPayAmount(30000);
        i.setClaimChannelType("KAKAO");
        i.setClaimChannelValue("https://pf.kakao.com/_rxepcj");
        return i;
    }

    // ════════════════════════════════════════════════════════════
    // 1) 통신사 단독
    // ════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("통신사 단독 청구")
    class TelecomOnly {

        @Test
        @DisplayName("1-A 수리비 > 최대한도(90만): 80만 기준 → 환급 60만")
        void overCap() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(telecom()), 900000, zeroAcc);

            assertThat(r).hasSize(1);
            assertThat(r.get(0).getSelfPayAmount()).isEqualTo(200000);   // 80만 × 25%
            assertThat(r.get(0).getExpectedAmount()).isEqualTo(600000);  // 80만 - 20만
            assertThat(r.get(0).getClaimOrder()).isEqualTo(1);
        }

        @Test
        @DisplayName("1-B 최소자부담 < 수리비 < 최대한도(60만): 정상 비율 → 환급 45만")
        void normalRange() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(telecom()), 600000, zeroAcc);

            assertThat(r.get(0).getSelfPayAmount()).isEqualTo(150000);   // 60만 × 25%
            assertThat(r.get(0).getExpectedAmount()).isEqualTo(450000);  // 60만 - 15만
        }

        @Test
        @DisplayName("1-C 수리비 <= 최소자부담(2만): 환급 0 (자부담 3만이 더 큼)")
        void underMinSelfPay() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(telecom()), 20000, zeroAcc);

            assertThat(r.get(0).getSelfPayAmount()).isEqualTo(30000);    // 최소자부담
            assertThat(r.get(0).getExpectedAmount()).isEqualTo(0);       // 2만-3만<0 → 0
        }
    }

    // ════════════════════════════════════════════════════════════
    // 2) 카드사 단독
    // ════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("카드사 단독 청구")
    class CardOnly {

        @Test
        @DisplayName("2-A 남은 > 최대한도(30만): 10만 기준 → 환급 7만(최대)")
        void overCap() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(card()), 300000, zeroAcc);

            assertThat(r.get(0).getSelfPayAmount()).isEqualTo(30000);    // 정액
            assertThat(r.get(0).getExpectedAmount()).isEqualTo(70000);   // 10만 - 3만
        }

        @Test
        @DisplayName("2-B 자부담 < 남은 < 최대한도(6만): 환급 3만")
        void normalRange() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(card()), 60000, zeroAcc);

            assertThat(r.get(0).getExpectedAmount()).isEqualTo(30000);   // 6만 - 3만
        }

        @Test
        @DisplayName("2-C 남은 <= 자부담(2만): 환급 0")
        void underSelfPay() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(card()), 20000, zeroAcc);

            assertThat(r.get(0).getExpectedAmount()).isEqualTo(0);       // 2만-3만<0 → 0
        }
    }

    // ════════════════════════════════════════════════════════════
    // 3) 통신사 + 카드사 (통신사 환급 후 남은 금액이 카드사 입력)
    // ════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("통신사 + 카드사 동시 청구")
    class TelecomAndCard {

        @Test
        @DisplayName("3-A 큰 수리비(90만): 통신사 60만 + 카드사 7만")
        void large() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(card(), telecom()), 900000, zeroAcc);

            // 정렬: 통신사가 먼저(claimOrder 1), 카드사가 나중(2)
            CalculationResult t = r.get(0);
            CalculationResult c = r.get(1);

            assertThat(t.getClaimOrder()).isEqualTo(1);
            assertThat(t.getProviderType()).isEqualTo("TELECOM");
            assertThat(t.getExpectedAmount()).isEqualTo(600000);  // 통신사
            // 통신사 후 남은 = 90만 - 60만 = 30만 → 카드사 base
            assertThat(c.getClaimOrder()).isEqualTo(2);
            assertThat(c.getBaseAmount()).isEqualTo(300000);
            assertThat(c.getExpectedAmount()).isEqualTo(70000);   // 카드사 최대
        }

        @Test
        @DisplayName("3-B 중간 수리비(60만): 통신사 45만 + 카드사 7만")
        void medium() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(card(), telecom()), 600000, zeroAcc);

            assertThat(r.get(0).getExpectedAmount()).isEqualTo(450000); // 통신사
            assertThat(r.get(1).getBaseAmount()).isEqualTo(150000);     // 남은
            assertThat(r.get(1).getExpectedAmount()).isEqualTo(70000);  // 카드사 최대
        }

        @Test
        @DisplayName("3-C 통신사 후 남은게 작음(13만): 통신사 9.75만 + 카드사 2,500")
        void smallRemainder() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(card(), telecom()), 130000, zeroAcc);

            assertThat(r.get(0).getExpectedAmount()).isEqualTo(97500);  // 13만×0.75
            assertThat(r.get(1).getBaseAmount()).isEqualTo(32500);      // 남은 3.25만
            assertThat(r.get(1).getExpectedAmount()).isEqualTo(2500);   // 3.25만 - 3만
        }
    }

    // ════════════════════════════════════════════════════════════
    // 4) 추가 경우의 수
    // ════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("추가 경계/예외 케이스")
    class EdgeCases {

        @Test
        @DisplayName("연간 누적 한도 거의 참: room 만큼만 환급")
        void annualAmountAlmostFull() {
            // KT 연한도 80만, 이미 79만 받음 → room 1만
            SettlementCalculator.AnnualAccumulatorLookup acc =
                    policyId -> new SettlementCalculator.AnnualAccumulator(0, 790000);

            List<CalculationResult> r =
                    calculator.calculate(List.of(telecom()), 600000, acc);

            assertThat(r.get(0).getExpectedAmount()).isEqualTo(10000);   // 45만이지만 room 1만으로 잘림
        }

        @Test
        @DisplayName("연간 청구 횟수 초과: 환급 0")
        void annualCountExceeded() {
            // KT 연횟수 3, 이미 3회 → 0
            SettlementCalculator.AnnualAccumulatorLookup acc =
                    policyId -> new SettlementCalculator.AnnualAccumulator(3, 0);

            List<CalculationResult> r =
                    calculator.calculate(List.of(telecom()), 600000, acc);

            assertThat(r.get(0).getExpectedAmount()).isEqualTo(0);
        }

        @Test
        @DisplayName("보험 0개(빈 스냅샷): 빈 결과")
        void emptySnapshot() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(), 600000, zeroAcc);

            assertThat(r).isEmpty();
        }

        @Test
        @DisplayName("카드사만 있고 통신사 없음: 카드사가 전체 수리비를 base로 받음")
        void cardOnlyNoTelecom() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(card()), 500000, zeroAcc);

            assertThat(r).hasSize(1);
            assertThat(r.get(0).getBaseAmount()).isEqualTo(500000);     // 통신사 안 거치고 전체
            assertThat(r.get(0).getExpectedAmount()).isEqualTo(70000);  // min(50만,10만)-3만
        }

        @Test
        @DisplayName("정렬 검증: 입력이 [카드사, 통신사] 여도 통신사가 먼저 계산됨")
        void orderingAlwaysTelecomFirst() {
            List<CalculationResult> r =
                    calculator.calculate(List.of(card(), telecom()), 600000, zeroAcc);

            assertThat(r.get(0).getProviderType()).isEqualTo("TELECOM");
            assertThat(r.get(1).getProviderType()).isEqualTo("CARD");
        }
    }
}