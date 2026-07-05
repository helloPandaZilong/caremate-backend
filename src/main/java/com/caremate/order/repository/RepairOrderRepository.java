package com.caremate.order.repository;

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
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RepairOrderRepository extends JpaRepository<RepairOrder, Long> {

    // ── 고객용 주문 조회(RepairOrderService)에서 사용 ──
    Page<RepairOrder> findAllByMemberIdOrderByCreatedAtDesc(Long memberId, Pageable pageable);

    Optional<RepairOrder> findByIdAndMemberId(Long id, Long memberId);

    @Query("select o from RepairOrder o where o.memberId = :memberId and o.status in :statuses")
    List<RepairOrder> findInProgressByMember(@Param("memberId") Long memberId,
                                             @Param("statuses") Collection<OrderStatus> statuses);

    boolean existsByOrderNo(String orderNo);

    /**
     * 접수 목록 필터 검색 (status, dateFrom, dateTo, customerName 모두 선택값).
     * GET /api/shop/orders?status=&dateFrom=&dateTo=&customerName=&page=&size=
     */
    @Query(value = """
            SELECT o FROM RepairOrder o
            WHERE o.repairShopId = :shopId
              AND (:#{#statuses == null || #statuses.isEmpty()} = true OR o.status IN :statuses)
              AND (:dateFrom IS NULL OR FUNCTION('DATE', o.reservedVisitAt) >= :dateFrom)
              AND (:dateTo IS NULL OR FUNCTION('DATE', o.reservedVisitAt) <= :dateTo)
              AND (:customerName IS NULL OR EXISTS (
                    SELECT m FROM Member m
                    WHERE m.id = o.memberId
                    AND LOWER(m.name) LIKE LOWER(CONCAT('%', :customerName, '%'))
                  ))
            ORDER BY o.createdAt DESC
            """,
            countQuery = """
            SELECT COUNT(o) FROM RepairOrder o
            WHERE o.repairShopId = :shopId
              AND (:#{#statuses == null || #statuses.isEmpty()} = true OR o.status IN :statuses)
              AND (:dateFrom IS NULL OR FUNCTION('DATE', o.reservedVisitAt) >= :dateFrom)
              AND (:dateTo IS NULL OR FUNCTION('DATE', o.reservedVisitAt) <= :dateTo)
              AND (:customerName IS NULL OR EXISTS (
                    SELECT m FROM Member m
                    WHERE m.id = o.memberId
                    AND LOWER(m.name) LIKE LOWER(CONCAT('%', :customerName, '%'))
                  ))
            """)
    Page<RepairOrder> searchByShop(@Param("shopId") Long shopId,
                                    @Param("statuses") List<OrderStatus> statuses,
                                    @Param("dateFrom") LocalDate dateFrom,
                                    @Param("dateTo") LocalDate dateTo,
                                    @Param("customerName") String customerName,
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
     * A/S 접수 시 예약 시간대 혼잡도 조회용 — 같은 수리점, 같은 방문 일시로
     * 수리점이 수락한(ACCEPTED 이후) 확정 예약 건수.
     */
    long countByRepairShopIdAndReservedVisitAtAndStatusIn(
            Long repairShopId, LocalDateTime reservedVisitAt, Collection<OrderStatus> includedStatuses);

    /**
     * 관리자 청구 모니터링 — CLAIM_REQUESTED 상태인 전체 건 조회.
     * 이 중 claim_package_logs 미존재 건을 Service 레이어에서 필터링한다.
     */
    @Query("SELECT o FROM RepairOrder o WHERE o.status = 'CLAIM_REQUESTED' ORDER BY o.createdAt DESC")
    List<RepairOrder> findAllClaimRequestedOrders();

    interface NoShowWarningTarget {
        Long getOrderId();
        Long getShopMemberId();
        String getOrderNo();
        LocalDateTime getReservedVisitAt();
    }

    @Query(value = """
        SELECT ro.id AS orderId,
               rs.member_id AS shopMemberId,
               ro.order_no AS orderNo,
               ro.reserved_visit_at AS reservedVisitAt
        FROM repair_orders ro
        JOIN repair_shops rs ON rs.id = ro.repair_shop_id
        WHERE ro.status = 'ACCEPTED'
          AND ro.reserved_visit_at <= :warningThreshold
          AND ro.reserved_visit_at > :noShowThreshold
        """, nativeQuery = true)
    List<NoShowWarningTarget> findNoShowWarningTargets(
            @Param("warningThreshold") LocalDateTime warningThreshold,
            @Param("noShowThreshold") LocalDateTime noShowThreshold
    );
}
