package com.caremate.member.support;

import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ShopProfile 인터페이스의 실제 JPA 구현체.
 * ShopProfileImplStub을 대체하며, repair_shops 테이블에 실제 레코드를 저장합니다.
 */
@Component
@RequiredArgsConstructor
public class JpaShopProfileAdapter implements ShopProfile {

    private final RepairShopRepository repairShopRepository;

    /**
     * 사업자번호 중복 여부 확인.
     * repair_shops 테이블에 이미 동일한 사업자번호가 존재하는지 조회합니다.
     */
    @Override
    public boolean existByBusinessNumber(String businessNumber) {
        return repairShopRepository.existsByBusinessNumber(businessNumber);
    }

    /**
     * 수리점 가입 대기 레코드 생성.
     * repair_shops.status = INACTIVE 상태로 저장하며,
     * 관리자 승인 시 JpaShopApprovalAdapter.activateShop()에서 ACTIVE로 변경됩니다.
     */
    @Override
    public void createPendingShop(Long memberId, ShopRegistration reg) {
        RepairShop shop = RepairShop.builder()
                .memberId(memberId)
                .businessNumber(reg.businessNumber())
                .shopName(reg.shopName())
                .address(reg.address())
                // Double → BigDecimal 변환 (RepairShop.latitude/longitude는 BigDecimal 타입)
                .latitude(BigDecimal.valueOf(reg.latitude()))
                .longitude(BigDecimal.valueOf(reg.longitude()))
                .phone(reg.phone())
                .status(RepairShop.ShopStatus.INACTIVE) // 가입 직후 승인 대기 상태
                .feeRate(10)
                .updatedAt(LocalDateTime.now())
                .build();

        repairShopRepository.save(shop);
    }
}
