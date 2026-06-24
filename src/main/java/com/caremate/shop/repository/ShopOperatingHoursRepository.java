package com.caremate.shop.repository;

import com.caremate.shop.entity.ShopOperatingHours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShopOperatingHoursRepository extends JpaRepository<ShopOperatingHours, Long> {
    List<ShopOperatingHours> findAllByRepairShopIdOrderByDayOfWeekAsc(Long repairShopId);
    Optional<ShopOperatingHours> findByRepairShopIdAndDayOfWeek(Long repairShopId, Integer dayOfWeek);
    void deleteByRepairShopId(Long repairShopId);
}
