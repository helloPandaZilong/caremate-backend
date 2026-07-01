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

    // 월별 배치용 — 특정 연월에 결제 완료(paidAt 기준)된 결제 목록
    // 주의: repair_orders.status 를 조건으로 걸지 않는다.
    // payments 는 PAYMENT_COMPLETED 전이 시점에만 생성되므로 존재 자체가 결제완료를 의미하며,
    // 이후 청구가 진행되어 ro.status 가 CLAIM_REQUESTED/CLAIM_COMPLETED 로 바뀌어도
    // 매출 정산 집계 대상에서 빠지면 안 된다(기획서 11.6 — SETTLED는 청구 완료 여부와 무관).
    @Query("SELECT p FROM Payment p " +
           "WHERE FUNCTION('DATE_FORMAT', p.paidAt, '%Y-%m') = :settlementMonth")
    List<Payment> findCompletedPaymentsByMonth(@Param("settlementMonth") String settlementMonth);

    // 배치 N+1 방지 — repairOrderId 목록으로 한 번에 조회
    List<Payment> findAllByRepairOrderIdIn(List<Long> repairOrderIds);

    // 수리점 정산 화면용 — 특정 수리점 + 특정 연월(paidAt 기준) 결제 목록 (건별 내역)
    // 정산 배치 집계(findCompletedPaymentsByMonth)와 동일하게 ro.status 를 조건에 넣지 않는다.
    @Query("SELECT p FROM Payment p " +
           "JOIN RepairOrder ro ON ro.id = p.repairOrderId " +
           "WHERE ro.repairShopId = :repairShopId " +
           "AND FUNCTION('DATE_FORMAT', p.paidAt, '%Y-%m') = :settlementMonth " +
           "ORDER BY p.paidAt DESC")
    List<Payment> findByShopAndMonth(@Param("repairShopId") Long repairShopId,
                                      @Param("settlementMonth") String settlementMonth);
}
