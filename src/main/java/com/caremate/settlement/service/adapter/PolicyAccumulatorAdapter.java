package com.caremate.settlement.service.adapter;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.insurance.entity.MemberInsurancePolicy;
import com.caremate.insurance.repository.MemberInsurancePolicyRepository;
import com.caremate.settlement.service.port.PolicyAccumulatorPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 기능 A(결제 후 정산 엔진 - 올해 누적 조회)
 *
 * PolicyAccumulatorPort 구현체.
 *
 * member_insurance_policies 의 annual_claim_count / annual_claimed_amount 를 읽고 가산한다.
 *
 * 가정: 아래 엔티티/메서드 이름은 2번 실제 코드를 받기 전 합리적 가정이다.
 * 2번 엔티티를 받으면 import 와 메서드명(getAnnualClaimCount 등)만 맞추면 된다.
 * - MemberInsurancePolicy.getAnnualClaimCount() / getAnnualClaimedAmount()  (조회)
 * - MemberInsurancePolicy.addAnnualClaim(int expectedAmount)                (가산: count+1, amount+=expected)
 * 만약 2번 엔티티에 가산 메서드가 없으면, setter 로 직접 더하거나 2번에게 메서드 추가를 요청한다
 *
 * 주의: 이 컬럼은 insurance(소유)/정산·청구(가산)/batch(초기화) 공동 사용 지점.
 * @Transactional 은 호출자(ClaimPackageService.requestClaim)가 이미 열었으므로 여기선 열지 않는다
 * (영속 상태 엔티티 변경 → dirty checking 으로 같은 트랜잭션에서 flush).</p>
 */
@Component
@RequiredArgsConstructor
public class PolicyAccumulatorAdapter implements PolicyAccumulatorPort {

    private final MemberInsurancePolicyRepository policyRepository;

    @Override
    public Accumulator getAccumulator(Long policyId) {
        MemberInsurancePolicy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "가입 보험 없음: " + policyId));
        return new Accumulator(
                policy.getAnnualClaimCount(),
                policy.getAnnualClaimedAmount());
    }

    @Override
    public void addAccumulation(Long policyId, int expectedAmount) {
        MemberInsurancePolicy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "가입 보험 없음: " + policyId));
        // count += 1, claimedAmount += expectedAmount (엔티티 메서드에 위임)
        policy.addAnnualClaim(expectedAmount);
    }
}