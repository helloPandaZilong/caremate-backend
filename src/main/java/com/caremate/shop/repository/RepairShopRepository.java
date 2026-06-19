package com.caremate.shop.repository;

import com.caremate.shop.entity.RepairShop;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RepairShopRepository extends JpaRepository<RepairShop, Long> {

    Optional<RepairShop> findByMemberId(Long memberId);
}
