package com.caremate.shop.support;

import java.util.List;

public interface ShopApproval {
    List<PendingShop> findPendingShops();

    PendingShop findPendingShop(Long memberId);

    // 활성화된 수리점
    void activateShop(Long memberId);

    record PendingShop(Long memberId, String email, String managerName, String businessNumber, String repairShopName,
                       String address) {
    }
}
