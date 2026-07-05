package com.caremate.batch.repository;

import com.caremate.batch.entity.MonthlySettlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MonthlySettlementRepository extends JpaRepository<MonthlySettlement, Long> {

    // 수리점 + 연월로 정산 조회 (UNIQUE 키 기반)
    Optional<MonthlySettlement> findByRepairShopIdAndSettlementMonth(Long repairShopId, String settlementMonth);

    // 동일 연월 SUCCESS 존재 여부 확인 (중복 실행 방지)
    boolean existsBySettlementMonth(String settlementMonth);

    // 수리점별 정산 목록 조회 (최신순)
    List<MonthlySettlement> findByRepairShopIdOrderBySettlementMonthDesc(Long repairShopId);

    // 특정 연월 전체 수리점 정산 조회 (관리자 통계용)
    List<MonthlySettlement> findBySettlementMonth(String settlementMonth);

    // 특정 연월 + 청구 상태로 조회 (일괄 발송 대상 필터)
    List<MonthlySettlement> findBySettlementMonthAndBillingStatus(
            String settlementMonth, MonthlySettlement.BillingStatus billingStatus);

    List<MonthlySettlement> findByBillingStatusAndDueDateAndDueRemindedAtIsNull(
            MonthlySettlement.BillingStatus billingStatus,
            String dueDate
    );
    // 대시보드 — 수리점 전체 정산 누적 총액
    @Query("SELECT COALESCE(SUM(m.totalPaymentAmount), 0) FROM MonthlySettlement m")
    Long sumTotalPaymentAmount();

    // 대시보드 — 월별 수리점 정산 총액 집계 (최근 N개월, settlementMonth "yyyy-MM" 문자열 비교)
    // 반환: [settlementMonth(String), totalPaymentAmount 합계(Long)]
    @Query("SELECT m.settlementMonth, COALESCE(SUM(m.totalPaymentAmount), 0) " +
           "FROM MonthlySettlement m WHERE m.settlementMonth >= :fromMonth " +
           "GROUP BY m.settlementMonth ORDER BY m.settlementMonth ASC")
    List<Object[]> findMonthlySettlementTotals(@Param("fromMonth") String fromMonth);
}
