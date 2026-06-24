package com.caremate.settlement.repository;

import com.caremate.settlement.entity.InsuranceClaim;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InsuranceClaimRepository extends JpaRepository<InsuranceClaim, Long> {

    /** 한 결제건에 속한 모든 청구(통신사+카드사) 조회 */
    List<InsuranceClaim> findByPaymentId(Long paymentId);

    /** 멱등 가드용: 이미 산출된 청구가 있는지 */
    boolean existsByPaymentId(Long paymentId);
}