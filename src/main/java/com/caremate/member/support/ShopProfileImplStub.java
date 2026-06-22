package com.caremate.member.support;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ShopProfileImplStub implements ShopProfile{

    @Override
    public boolean existByBusinessNumber(String businessNumber) {
        return false;
    }

    @Override
    public void createPendingShop(Long memberId, ShopRegistration reg) {
        log.info("[STUB] repair_shops 생성 생략 memberId={} biz={}", memberId, reg.businessNumber());
    }
}
