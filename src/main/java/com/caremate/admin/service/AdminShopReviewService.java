package com.caremate.admin.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.member.entity.Member;
import com.caremate.member.entity.MemberStatus;
import com.caremate.member.entity.Role;
import com.caremate.member.repository.MemberRepository;
import com.caremate.shop.support.ShopApproval;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminShopReviewService {
    private final MemberRepository memberRepository;
    private final ShopApproval shopApprovalPort;
    private final ApplicationEventPublisher eventPublisher;   // 알림(3번)·감사(audit) 트리거용

    @Transactional(readOnly = true)
    public List<ShopApproval.PendingShop> getPending() {
        return shopApprovalPort.findPendingShops();
    }

    /** 승인: members ACTIVE + repair_shops ACTIVE + REPAIR_SHOP_APPROVED 알림 */
    @Transactional
    public void approve(Long shopMemberId, Long adminId) {
        Member member = loadShopMember(shopMemberId);
        if (member.getStatus() != MemberStatus.INACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "승인 대기 상태가 아닙니다.");
        }
        member.approve();                       // members.status = ACTIVE (더티체킹)
        shopApprovalPort.activateShop(shopMemberId);   // repair_shops.status = ACTIVE

        // 커밋 후 알림 발송(3번 NotificationService가 AFTER_COMMIT 구독) — 5장 이벤트 참고
        eventPublisher.publishEvent(new ShopApprovedEvent(shopMemberId, adminId));
    }

    /** 반려: 본 MVP는 계정을 BLOCKED로 처리(재가입 정책은 운영 합의) */
    @Transactional
    public void reject(Long shopMemberId, Long adminId, String reason) {
        Member member = loadShopMember(shopMemberId);
        if (member.getStatus() != MemberStatus.INACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "승인 대기 상태가 아닙니다.");
        }
        member.block();
    }

    private Member loadShopMember(Long shopMemberId) {
        Member member = memberRepository.findById(shopMemberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        if (member.getRole() != Role.REPAIR_SHOP) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "수리점 계정이 아닙니다.");
        }
        return member;
    }

    public record ShopApprovedEvent(Long shopMemberId, Long adminId) {}
}
