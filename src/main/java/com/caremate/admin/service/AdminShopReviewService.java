package com.caremate.admin.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.member.entity.Member;
import com.caremate.member.entity.MemberStatus;
import com.caremate.member.entity.Role;
import com.caremate.member.repository.MemberRepository;
import com.caremate.notification.event.ShopApprovedNotificationEvent;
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

    @Transactional(readOnly = true)
    public ShopApproval.PendingShop getPendingDetail(Long shopMemberId) {
        Member member = loadShopMember(shopMemberId);
        if (member.getStatus() != MemberStatus.INACTIVE) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "승인 대기 중인 수리점이 아닙니다.");
        }
        return shopApprovalPort.findPendingShop(shopMemberId);
    }

    /** 승인: members ACTIVE + repair_shops ACTIVE + REPAIR_SHOP_APPROVED 알림 */
    @Transactional
    public void approve(Long shopMemberId, Long adminId) {
        Member member = loadShopMember(shopMemberId);
        if (member.getStatus() != MemberStatus.INACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "승인 대기 상태가 아닙니다.");
        }
        member.approve();                              // members.status = ACTIVE (더티체킹)
        shopApprovalPort.activateShop(shopMemberId);   // repair_shops.status = ACTIVE

        // ShopApprovedNotificationEvent는 NotificationEvent를 구현하므로
        // NotificationEventListener가 AFTER_COMMIT 시점에 수신하여 알림을 저장·발송합니다.
        eventPublisher.publishEvent(new ShopApprovedNotificationEvent(shopMemberId));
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

    // ShopApprovedEvent 내부 record는 ShopApprovedNotificationEvent로 교체되어 삭제됨
}
