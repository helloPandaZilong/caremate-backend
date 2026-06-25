package com.caremate.member.support;

public interface ShopProfile {

    boolean existByBusinessNumber(String businessNumber);
    void createPendingShop(Long memberId,ShopRegistration reg);

    record ShopRegistration(
            String businessNumber,
            String shopName,
            String address,
            Double latitude,
            Double longitude,
            String phone
    ) { }
}
