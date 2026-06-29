package com.caremate.shop.repository;

import com.caremate.shop.entity.ShopOperatingHours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShopOperatingHoursRepository extends JpaRepository<ShopOperatingHours, Long> {

    List<ShopOperatingHours> findByRepairShopIdOrderByDayOfWeek(Long repairShopId);

    void deleteByRepairShopId(Long repairShopId);
}
