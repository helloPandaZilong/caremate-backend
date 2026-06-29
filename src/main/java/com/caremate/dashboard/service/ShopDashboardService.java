package com.caremate.dashboard.service;

import com.caremate.dashboard.dto.DashboardResponse;
import com.caremate.dashboard.mapper.ShopDashboardMapper;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.security.AuthUtil;
import com.caremate.order.entity.OrderStatus;
import com.caremate.shop.repository.RepairShopRepository; // cross-domain: 자점 ID 조회용 (shop 패키지 소유)
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ShopDashboardService {

    private static final int RECENT_ORDER_LIMIT = 5;

    private final ShopDashboardMapper dashboardMapper;
    private final RepairShopRepository repairShopRepository;
    private final AuthUtil authUtil;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        Long memberId = authUtil.getCurrentMemberId();
        Long shopId = repairShopRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "수리점 정보를 찾을 수 없습니다."))
                .getId();

        long receivedCount = dashboardMapper.countByShopAndStatus(shopId, OrderStatus.RECEIVED.name());
        long inRepairCount = dashboardMapper.countByShopAndStatus(shopId, OrderStatus.IN_REPAIR.name());
        long repairDoneCountToday = dashboardMapper.countRepairDoneToday(shopId);
        List<DashboardResponse.RecentOrderItem> recentOrders =
                dashboardMapper.findRecentOrders(shopId, RECENT_ORDER_LIMIT);

        return new DashboardResponse(receivedCount, inRepairCount, repairDoneCountToday, recentOrders);
    }
}
