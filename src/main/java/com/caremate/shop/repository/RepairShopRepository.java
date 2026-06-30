package com.caremate.shop.repository;

import com.caremate.shop.entity.RepairShop;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RepairShopRepository extends JpaRepository<RepairShop, Long> {

    Optional<RepairShop> findByMemberId(Long memberId);

    List<RepairShop> findAllByMemberIdIn(List<Long> memberIds);

    // 고객용 수리점 목록 조회(RepairShopService)에서 사용
    List<RepairShop> findAllByStatus(RepairShop.ShopStatus status);

    // 사업자번호 중복 확인 — JpaShopProfileAdapter에서 사용
    boolean existsByBusinessNumber(String businessNumber);
}
