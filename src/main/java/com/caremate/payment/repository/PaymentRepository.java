package com.caremate.payment.repository;

import com.caremate.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // 주문 ID로 결제 조회 (1:1)
    Optional<Payment> findByRepairOrderId(Long repairOrderId);

    // 주문 ID로 결제 존재 여부 확인 (멱등 가드)
    boolean existsByRepairOrderId(Long repairOrderId);
}
