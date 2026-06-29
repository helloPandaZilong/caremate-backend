package com.caremate.settlement.service;

import com.caremate.settlement.dto.CalculationResult;
import com.caremate.settlement.dto.InsuranceSnapshotItem;
import com.caremate.settlement.dto.SettlementResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 기능 A(결제 후 정산 엔진 - 결제 금액으로 환급액 계산)
 * 추가기능(결제 전 확정 수리비로 환급액 계산)
 *
 * 보험환급액 계산기
 * 이 계산기는 데이터베이스(DB)를 건드리지 않음.
 *
 * 입력(보험 스냅샷 목록 + 환급 계산의 기준 금액 (결제 전이면 확정 수리비, 결제 후면 결제 금액) + 보험별 연간 누적값)만 받아 결과 목록을 돌려줌.
 *
 */
@Component
public class SettlementCalculator {

    /**
     * 보험 여러 개를 순서대로 계산해서, 각각 얼마 돌려받는지 목록으로 돌려줌.
     *
     * @param snapshot          고객이 가입한 보험들의 약관 목록 (접수할 때 동결된 보험 목록) (repair_orders.insurance_snapshot)
     * @param baseAmount        환급 계산의 기준 금액 (결제 전이면 확정 수리비, 결제 후면 결제 금액)
     * @param accumulatorLookup 보험별 현재 연간 누적값 조회 (policyId → 누적 상태), "이 보험 올해 얼마나 썼는가?"
     * @return claimOrder 순으로 정렬된 계산 결과 목록, 보험별 계산 결과 목록 (통신사 결과, 카드사 결과 ...)
     */
    public List<CalculationResult> calculate(List<InsuranceSnapshotItem> snapshot,
                                             int baseAmount,
                                             AnnualAccumulatorLookup accumulatorLookup) {

        // [1단계] 보험들 우선순위 정렬: 통신사 먼저, 카드사 나중.
        // claimOrder 는 여기서 1부터 재채번.
        List<InsuranceSnapshotItem> ordered = new ArrayList<>(snapshot); // 원본을 건드리지 않으려고 복사본 생성
        ordered.sort(Comparator
                .comparing((InsuranceSnapshotItem i) -> i.isTelecom() ? 0 : 1) // 통신사면 0번(앞), 카드사면 1번(뒤)
                .thenComparing(i -> i.getProviderName() == null ? "" : i.getProviderName())); // 같으면 이름순으로 정리

        List<CalculationResult> results = new ArrayList<>();

        int remaining = baseAmount; // 다음 보험에 넘길 잔여 금액.
        int claimOrder = 1; // 순번표. 통신사=1번, 카드사=2번

        // [2단계] 줄 세운 보험을 하나씩 꺼내서 계산 (통신사부터)
        for (InsuranceSnapshotItem item : ordered) {
            int base = remaining; //  1단계는 total, 그 다음은 직전 환급을 뺀 잔여

            // 이 보험이 올해 이미 얼마나 썼는지 물어봄 (한도 넘었는지 확인하려고)
            AnnualAccumulator acc = accumulatorLookup.lookup(item.getPolicyId());

            int expected = calculateSingle(item, base, acc); // 이 보험이 돌려줄 금액 계산(아래 메서드)
            int selfPay = calculateSelfPay(item, base); // 이 보험에서 고객이 내야 하는 자기부담금

            // 계산 결과 1개를 만들어서 상자에 담음.
            results.add(CalculationResult.builder()
                    .policyId(item.getPolicyId())                   // 어느 보험인지 번호
                    .claimOrder(claimOrder)                         // 몇 번째로 계산했는지 (1=통신사, 2=카드사)
                    .providerType(item.getProviderType())           // 통신사? 카드사?
                    .providerName(item.getProviderName())           // KT? 하나카드?
                    .baseAmount(base)                               // 계산 기준 금액
                    .selfPayAmount(selfPay)                         // 고객 자기부담금
                    .expectedAmount(expected)                       // 돌려받는 금액
                    .claimChannelType(item.getClaimChannelType())   // 제출 방법 (웹사이트, 카카오)
                    .claimChannelValue(item.getClaimChannelValue()) // 제출 사이트 주소
                    .build());

            // 다음 보험(카드사)의 base = 현재까지 환급하고 남은 금액
            remaining = remaining - expected;
            if (remaining < 0) {
                remaining = 0;
            }
            claimOrder++; // 순번표를 다음 번호로 (1 → 2)
        }

        return results; // 다 계산한 결과
    }

    /** 단일 보험 연산
     *  보험 "1개"가 얼마 돌려줄지 계산하는 기능
     *  (calculate메서드가 보험마다 이 메서드를 한번씩 호출)
     *  예상 환급액 반환.
     */
    private int calculateSingle(InsuranceSnapshotItem item, int base, AnnualAccumulator acc) {

        int selfPay = calculateSelfPay(item, base); //고객이 낼 자기부담금

        // 돌려받는 금액 기본 공식:
        // (기준금액 vs 이 보험의 1회 최대 한도 중 작은 값) - 자기부담금
        // 한도 적용: MIN(base, 사고당 한도) - 자기부담금
        // 예) min(700,000, 700,000) - 175,000 = 525,000
        int coverageCap = item.getCoveragePerIncident() == null ? base : item.getCoveragePerIncident(); // 1회 보상 한도
        int expected = Math.min(base, coverageCap) - selfPay;
        if (expected < 0) { // 빼고 나서 마이너스면 0 (돌려받을 게 없음)
            expected = 0;
        }

        // [한도 제약 1] 올해 연간 한도가 거의 찼으면, 남은 만큼만 돌려줌.
        // 연간 누적 한도 제약
        if (item.getAnnualLimit() != null) {
            int room = item.getAnnualLimit() - acc.getClaimedAmount();
            if (room < 0) {
                room = 0;
            }
            if (expected > room) {
                expected = room;
            }
        }

        // [한도 제약 2] 올해 청구 "횟수"를 다 썼으면, 한 푼도 못 돌려줌 (0).
        // 연간 청구 횟수 초과 시 0
        if (item.getAnnualClaimLimit() != null
                && acc.getClaimCount() >= item.getAnnualClaimLimit()) {
            expected = 0;
        }

        return expected; // 이 보험이 돌려줄 최종 금액
    }

    /**
     * 자기부담금(=고객이 직접 내야 하는 몫) 계산.
     * 보험은 두 종류가 있음.
     * - FIXED(고정형): self_pay_amount 그대로
     * - RATE(비율형) : MAX(base × (rate/100), min_self_pay_amount)  ※ rate 는 퍼센트 정수형이므로 /100 필수
     *
     * - FIXED(고정형): "무조건 3만원은 네가 내" → 그 고정 금액 그대로
     * - RATE(비율형) : "수리비의 25%는 네가 내, 단 최소 3만원" → 둘 중 큰 값
     */
    private int calculateSelfPay(InsuranceSnapshotItem item, int base) {
        if (item.isFixed()) { // 고정형이면
            return item.getSelfPayAmount() == null ? 0 : item.getSelfPayAmount(); // 정해진 고정액 그대로
        }
        // RATE — 자기부담금도 "min(최대가입금액, 손해액)" 기준으로 계산해야 한다.
        // (예: 수리비 90만, 최대가입 80만이면 80만 × 25% = 20만. 90만 기준 아님)
        int cap = item.getCoveragePerIncident() == null ? base : item.getCoveragePerIncident();
        int rateBase = Math.min(base, cap);

        // 비율형(RATE)
        BigDecimal rate = item.getSelfPayRate() == null ? BigDecimal.ZERO : item.getSelfPayRate(); // 비율 (예: 25.00)
        int hypothetical = BigDecimal.valueOf(rateBase) // 기준금액을
                .multiply(rate)                     // 비율과 곱하고  (700,000 × 25.00)
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP) // 100으로 나눔 (퍼센트) → 175,000
                .intValue();                        // 결과를 정수로
        int floor = item.getMinSelfPayAmount() == null ? 0 : item.getMinSelfPayAmount(); // 최소 자기부담금 (예: 30,000)
        return Math.max(hypothetical, floor);  // 계산값과 최소값 중 "큰 쪽"을 내야 함.
    }

    /**
     * 보험별 현재 연간 누적값 조회 함수형 인터페이스
     * 이 보험이 올해 이미 얼마나 썼는지 물어봄 (한도 넘었는지 확인하려고)
     */
    public interface AnnualAccumulatorLookup {
        AnnualAccumulator lookup(Long policyId); // 보험번호를 주면 → 누적 사용량을 돌려줌
    }

    /**
     * "올해 누적 사용량" 정보를 담는 작은 상자.
     *   - claimCount   : 올해 몇 번 청구했나
     *   - claimedAmount: 올해 얼마 받았나
     *
     *   member_insurance_policies.annual_claim_count / annual_claimed_amount
     */
    public static class AnnualAccumulator {
        private final int claimCount; // 청구 횟수
        private final int claimedAmount; // 받은 금액 누적

        public AnnualAccumulator(int claimCount, int claimedAmount) {
            this.claimCount = claimCount;
            this.claimedAmount = claimedAmount;
        }

        public int getClaimCount() {
            return claimCount;
        }

        public int getClaimedAmount() {
            return claimedAmount;
        }
    }
}