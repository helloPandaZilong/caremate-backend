package com.caremate.shop.support;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.member.entity.Member;
import com.caremate.member.entity.MemberStatus;
import com.caremate.member.entity.Role;
import com.caremate.member.repository.MemberRepository;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * ShopApproval 인터페이스의 실제 JPA 구현체.
 * MockShopApprovalAdapter를 대체하며, members·repair_shops 테이블을 실제 조회합니다.
 */
@Component
@RequiredArgsConstructor
public class JpaShopApprovalAdapter implements ShopApproval {

    private final MemberRepository memberRepository;
    private final RepairShopRepository repairShopRepository;

    /**
     * 승인 대기(INACTIVE) 상태의 수리점 전체 목록 조회.
     * members(role=REPAIR_SHOP, status=INACTIVE)를 먼저 가져온 후
     * memberId로 repair_shops를 조인하여 PendingShop DTO로 변환합니다.
     * 승인 대기 건은 운영 중 동시에 수십 건을 넘지 않으므로 in-memory 조인으로 처리합니다.
     */
    @Override
    public List<PendingShop> findPendingShops() {
        List<Member> pendingMembers =
                memberRepository.findByRoleAndStatus(Role.REPAIR_SHOP, MemberStatus.INACTIVE);

        return pendingMembers.stream()
                .map(this::toPendingShop)
                .filter(Objects::nonNull) // repair_shops 레코드가 아직 없는 경우 방어
                .toList();
    }

    /**
     * 특정 회원 ID의 승인 대기 수리점 단건 조회.
     * 상태/권한 검증은 AdminShopReviewService에서 수행하므로 여기서는 단순 조회만 합니다.
     */
    @Override
    public PendingShop findPendingShop(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "회원을 찾을 수 없습니다."));

        PendingShop result = toPendingShop(member);
        if (result == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "수리점 정보를 찾을 수 없습니다.");
        }
        return result;
    }

    /**
     * 수리점 계정 활성화: repair_shops.status → ACTIVE.
     * members.status 변경은 AdminShopReviewService에서 Member 더티체킹으로 처리됩니다.
     */
    @Override
    public void activateShop(Long memberId) {
        RepairShop shop = repairShopRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "수리점 정보를 찾을 수 없습니다."));

        // repair_shops.status = ACTIVE (변경 감지로 자동 UPDATE)
        shop.setStatus(RepairShop.ShopStatus.ACTIVE);
    }

    /** Member + RepairShop → PendingShop DTO 변환. repair_shops 레코드가 없으면 null 반환. */
    private PendingShop toPendingShop(Member member) {
        return repairShopRepository.findByMemberId(member.getId())
                .map(shop -> new PendingShop(
                        member.getId(),
                        member.getEmail(),
                        member.getName(),        // 담당자 이름
                        shop.getBusinessNumber(),
                        shop.getShopName(),
                        shop.getAddress()
                ))
                .orElse(null);
    }
}
