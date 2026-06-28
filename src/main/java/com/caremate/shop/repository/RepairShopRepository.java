package com.caremate.shop.repository;

import com.caremate.shop.entity.RepairShop;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RepairShopRepository extends JpaRepository<RepairShop, Long> {
    List<RepairShop> findAllByStatus(String status);
    Optional<RepairShop> findByMemberId(Long memberId);

    // 사업자번호 중복 확인 — JpaShopProfileAdapter에서 사용
    boolean existsByBusinessNumber(String businessNumber);
}
