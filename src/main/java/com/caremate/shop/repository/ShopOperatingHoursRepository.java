package com.caremate.shop.repository;

import com.caremate.shop.entity.ShopOperatingHours;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ShopOperatingHoursRepository extends JpaRepository<ShopOperatingHours, Long> {

    List<ShopOperatingHours> findByRepairShopIdOrderByDayOfWeek(Long repairShopId);

    @Modifying(clearAutomatically = true)
    @Query("DELETE FROM ShopOperatingHours h WHERE h.repairShopId = :repairShopId")
    void deleteByRepairShopId(@Param("repairShopId") Long repairShopId);
}
