package com.caremate.order.repository;

import com.caremate.order.entity.OrderImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderImageRepository extends JpaRepository<OrderImage, Long> {

    List<OrderImage> findByRepairOrderId(Long repairOrderId);
}
