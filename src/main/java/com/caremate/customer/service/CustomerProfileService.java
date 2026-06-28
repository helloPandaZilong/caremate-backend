package com.caremate.customer.service;

import com.caremate.customer.dto.CustomerProfileResponse;
import com.caremate.customer.dto.CustomerProfileUpdateRequest;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.member.entity.Member;
import com.caremate.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerProfileService {

    private final MemberRepository memberRepository;

    public CustomerProfileResponse getProfile(Long memberId) {
        Member member = getOrThrow(memberId);
        return CustomerProfileResponse.from(member);
    }

    /**
     * 고객 프로필 수정 (name, phoneNumber).
     * NOTE: 1번 Member 엔티티에 updateProfile(name, phoneNumber) 메서드가 추가되면 활성화.
     * 현재는 INTERNAL_ERROR 로 명시적으로 실패시켜 누락을 가시화한다.
     */
    @Transactional
    public CustomerProfileResponse updateProfile(Long memberId, CustomerProfileUpdateRequest req) {
        Member member = getOrThrow(memberId);
        // TODO(1번 연동): member.updateProfile(req.getName(), req.getPhoneNumber()); 추가 후 아래 라인 제거
        throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                "프로필 수정 기능 대기 중 - Member.updateProfile(name, phoneNumber) 추가 필요 (memberId=" + member.getId() + ")");
    }

    private Member getOrThrow(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "회원을 찾을 수 없습니다: " + memberId));
    }
}
