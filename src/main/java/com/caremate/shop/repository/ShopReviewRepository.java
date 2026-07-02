package com.caremate.shop.repository;

import com.caremate.shop.entity.ShopReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ShopReviewRepository extends JpaRepository<ShopReview, Long> {

    boolean existsByRepairOrderId(Long repairOrderId);

    Optional<ShopReview> findByRepairOrderId(Long repairOrderId);

    Page<ShopReview> findAllByRepairShopIdOrderByCreatedAtDesc(Long repairShopId, Pageable pageable);
}
