package com.caremate.settlement.repository;

import com.caremate.settlement.entity.InsuranceClaim;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 기능 A(결제 후 정산 엔진 - 환급액 계산 후 저장)
 */
public interface InsuranceClaimRepository extends JpaRepository<InsuranceClaim, Long> {

    // 한 결제건에 속한 모든 청구(통신사+카드사) 조회
    // 결제 ID로 청구 내역 조회 (환불 시 무효화용)
    List<InsuranceClaim> findByPaymentId(Long paymentId);

    // 고객 청구 내역 목록 (payments.member_id 기준, 페이징)
    @Query("SELECT ic FROM InsuranceClaim ic " +
           "JOIN Payment p ON ic.paymentId = p.id " +
           "WHERE p.memberId = :memberId " +
           "ORDER BY ic.createdAt DESC")
    Page<InsuranceClaim> findByMemberId(@Param("memberId") Long memberId, Pageable pageable);

    // 멱등 가드용: 이미 산출된 청구가 있는지
    boolean existsByPaymentId(Long paymentId);

    // 배치 N+1 방지 — paymentId 목록으로 한 번에 조회
    List<InsuranceClaim> findAllByPaymentIdIn(List<Long> paymentIds);
}