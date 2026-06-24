package com.caremate.shop.support;

import org.springframework.stereotype.Component;

import java.util.List;

// @Component 제거 — JpaShopApprovalAdapter로 교체되었습니다. 테스트 필요 시 @Primary로 다시 활성화하세요.
public class MockShopApprovalAdapter implements ShopApproval {

    @Override
    public List<PendingShop> findPendingShops() {
        // 테스트용 가짜 데이터 대입
        return List.of(
                new PendingShop(10L, "shop@test.com", "김파트너", "123-45-67890", "홍길동 수리점", "서울시 강남구")
        );
    }

    @Override
    public PendingShop findPendingShop(Long memberId) {
        return new PendingShop(memberId, "shop@test.com", "김파트너", "123-45-67890", "홍길동 수리점", "서울시 강남구");
    }

    @Override
    public void activateShop(Long memberId) {
        // 호출 시 콘솔에 로그만 찍어서 동작 확인
        System.out.println("▶ [4번 도메인 어댑터 로그] 수리점 계정 활성화 완료! MemberID: " + memberId);
    }
}