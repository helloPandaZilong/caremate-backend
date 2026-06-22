package com.caremate.dashboard.mapper;

import com.caremate.dashboard.dto.DashboardResponse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 대시보드 집계는 추천안에서 명시적으로 "MyBatis"로 지정되어 있어
 * JPA 대신 MyBatis 매퍼로 구현한다 (resources/mapper/ShopDashboardMapper.xml).
 */
@Mapper
public interface ShopDashboardMapper {

    long countByShopAndStatus(@Param("shopId") Long shopId, @Param("status") String status);

    long countRepairDoneToday(@Param("shopId") Long shopId);

    List<DashboardResponse.RecentOrderItem> findRecentOrders(@Param("shopId") Long shopId,
                                                               @Param("limit") int limit);
}
