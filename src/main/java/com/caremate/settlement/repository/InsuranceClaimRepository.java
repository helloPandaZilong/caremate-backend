package com.caremate.settlement.repository;

import com.caremate.settlement.entity.InsuranceClaim;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 임시 Repository — 5번 담당자의 실제 Repository 공유 시 교체
 */
public interface InsuranceClaimRepository extends JpaRepository<InsuranceClaim, Long> {

    // 결제 ID로 청구 내역 조회 (환불 시 무효화용)
    List<InsuranceClaim> findByPaymentId(Long paymentId);
}
