package com.caremate.order.repository;

import com.caremate.claim.entity.ClaimPackageLog;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RepairOrderRepository extends JpaRepository<RepairOrder, Long> {

    /**
     * 접수 목록 필터 검색 (status, date는 선택값).
     * GET /api/shop/orders?status=&date=&page=&size=
     */
    @Query("""
            SELECT o FROM RepairOrder o
            WHERE o.repairShopId = :shopId
              AND (:status IS NULL OR o.status = :status)
              AND (:date IS NULL OR FUNCTION('DATE', o.reservedVisitAt) = :date)
            ORDER BY o.createdAt DESC
            """)
    Page<RepairOrder> searchByShop(@Param("shopId") Long shopId,
                                    @Param("status") OrderStatus status,
                                    @Param("date") LocalDate date,
                                    Pageable pageable);

    /** 자점 데이터만 접근 가능 - 단순 조회용 */
    Optional<RepairOrder> findByIdAndRepairShopId(Long id, Long repairShopId);

    /**
     * 상태 전이 시 사용. repair_orders 테이블에 version 컬럼이 없어 낙관적 락(@Version)을
     * 쓸 수 없으므로, 비관적 락(SELECT ... FOR UPDATE)으로 동시 수정을 방지한다.
     * (동시 수정 시 락 대기/타임아웃 → 409 INVALID_STATE_TRANSITION)
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM RepairOrder o WHERE o.id = :id AND o.repairShopId = :shopId")
    Optional<RepairOrder> findByIdAndRepairShopIdForUpdate(@Param("id") Long id, @Param("shopId") Long shopId);

    /** NoShowScheduler 대상: ACCEPTED 상태이면서 reserved_visit_at 가 threshold 이전(=2시간 경과)인 건 */
    List<RepairOrder> findByStatusAndReservedVisitAtBefore(OrderStatus status, LocalDateTime threshold);

    /** 관리자 청구 모니터링 — 특정 상태 건수 */
    long countByStatus(OrderStatus status);

    /**
     * 관리자 청구 모니터링 — 실패 건 조회.
     * CLAIM_REQUESTED 상태이면서 claim_package_logs 에 기록이 없는 건 = 패키지 생성 실패로 멈춘 건.
     */
    @Query("""
            SELECT o FROM RepairOrder o
            WHERE o.status = 'CLAIM_REQUESTED'
              AND NOT EXISTS (
                  SELECT 1 FROM ClaimPackageLog l WHERE l.repairOrderId = o.id
              )
            ORDER BY o.createdAt DESC
            """)
    List<RepairOrder> findFailedClaimOrders();
}
