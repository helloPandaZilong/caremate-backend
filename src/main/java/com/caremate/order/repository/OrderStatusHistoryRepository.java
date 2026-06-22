package com.caremate.order.repository;

import com.caremate.order.entity.OrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, Long> {
    List<OrderStatusHistory> findAllByRepairOrderIdOrderByChangedAtAsc(Long repairOrderId);
}
