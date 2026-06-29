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

    Page<RepairOrder> findAllByMemberIdOrderByCreatedAtDesc(Long memberId, Pageable pageable);

    Optional<RepairOrder> findByIdAndMemberId(Long id, Long memberId);

    @Query("select o from RepairOrder o where o.memberId = :memberId and o.status in :statuses")
    List<RepairOrder> findInProgressByMember(@Param("memberId") Long memberId,
                                             @Param("statuses") Collection<OrderStatus> statuses);

    boolean existsByOrderNo(String orderNo);

    Optional<RepairOrder> findByIdAndRepairShopId(Long id, Long repairShopId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from RepairOrder o where o.id = :id and o.repairShopId = :shopId")
    Optional<RepairOrder> findByIdAndRepairShopIdForUpdate(@Param("id") Long id, @Param("shopId") Long shopId);

    @Query("select o from RepairOrder o where o.repairShopId = :shopId" +
           " and (:status is null or o.status = :status)" +
           " and (:date is null or cast(o.createdAt as localdate) = :date)" +
           " order by o.createdAt desc")
    Page<RepairOrder> searchByShop(@Param("shopId") Long shopId,
                                   @Param("status") OrderStatus status,
                                   @Param("date") LocalDate date,
                                   Pageable pageable);

    List<RepairOrder> findByStatusAndReservedVisitAtBefore(OrderStatus status, LocalDateTime threshold);
}
