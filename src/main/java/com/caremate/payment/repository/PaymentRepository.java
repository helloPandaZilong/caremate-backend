package com.caremate.payment.repository;

import com.caremate.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // 주문 ID로 결제 조회 (1:1)
    Optional<Payment> findByRepairOrderId(Long repairOrderId);

    // 주문 ID로 결제 존재 여부 확인 (멱등 가드)
    boolean existsByRepairOrderId(Long repairOrderId);

    // 월별 배치용 — 특정 연월에 PAYMENT_COMPLETED된 결제 목록 (수리점 ID 포함)
    // repair_orders.repair_shop_id 를 함께 조회
    @Query("SELECT p FROM Payment p " +
           "JOIN RepairOrder ro ON ro.id = p.repairOrderId " +
           "WHERE ro.status = 'PAYMENT_COMPLETED' " +
           "AND FUNCTION('DATE_FORMAT', p.paidAt, '%Y-%m') = :settlementMonth")
    List<Payment> findCompletedPaymentsByMonth(@Param("settlementMonth") String settlementMonth);

    // 배치 N+1 방지 — repairOrderId 목록으로 한 번에 조회
    List<Payment> findAllByRepairOrderIdIn(List<Long> repairOrderIds);
}
