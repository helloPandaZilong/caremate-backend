package com.caremate.shop.repository;

import com.caremate.shop.entity.RepairShop;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RepairShopRepository extends JpaRepository<RepairShop, Long> {
    List<RepairShop> findAllByStatus(String status);
}
