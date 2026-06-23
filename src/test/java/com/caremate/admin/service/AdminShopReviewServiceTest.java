package com.caremate.admin.service;

import com.caremate.member.entity.Member;
import com.caremate.member.entity.MemberStatus;
import com.caremate.member.entity.Role;
import com.caremate.member.repository.MemberRepository;
import com.caremate.shop.support.ShopApproval;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class) // Mockito 가짜 객체 기술 활성화
class AdminShopReviewServiceTest {

    @InjectMocks
    private AdminShopReviewService adminShopReviewService; // 테스트 대상 (가짜 객체들이 주입됨)

    @Mock
    private MemberRepository memberRepository;
    @Mock private ShopApproval shopApprovalPort;
    @Mock private ApplicationEventPublisher eventPublisher;

    @Test
    @DisplayName("수리점 가입 승인 로직 검증")
    void approve_success() {
        // [Given] 테스트 환경 준비
        Long shopMemberId = 10L;
        Long adminId = 1L;

        Member mockMember = mock(Member.class); // 가짜 회원 엔티티 생성
        given(mockMember.getStatus()).willReturn(MemberStatus.INACTIVE); // 현재 대기(INACTIVE) 상태로 세팅
        given(mockMember.getRole()).willReturn(Role.REPAIR_SHOP);        // 수리점 권한으로 세팅

        given(memberRepository.findById(shopMemberId)).willReturn(Optional.of(mockMember));

        // [When] 실제 우리가 만든 기능 실행
        adminShopReviewService.approve(shopMemberId, adminId);

        // [Then] 정상 동작했는지 확인 조작 (검증)
        verify(mockMember, times(1)).approve(); // 1. 회원 상태 변경 메서드가 실행되었는가?
        verify(shopApprovalPort, times(1)).activateShop(shopMemberId); // 2. 4번 도메인 어댑터가 실행되었는가?
        verify(eventPublisher, times(1)).publishEvent(any(Object.class)); // 3. 알림 이벤트가 성공적으로 던져졌는가?
    }
}
