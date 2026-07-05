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
     * 소셜 가입자의 전화번호 온보딩 입력도 이 경로로 저장된다.
     */
    @Transactional
    public CustomerProfileResponse updateProfile(Long memberId, CustomerProfileUpdateRequest req) {
        Member member = getOrThrow(memberId);
        member.updateProfile(req.getName(), req.getPhoneNumber());
        return CustomerProfileResponse.from(member);
    }

    private Member getOrThrow(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "회원을 찾을 수 없습니다: " + memberId));
    }
}
