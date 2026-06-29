package com.caremate.admin.service;

import com.caremate.admin.dto.LmsShopStatusResponse;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.response.PageResponse;
import com.caremate.lms.entity.GuideConfirmation;
import com.caremate.lms.entity.GuideType;
import com.caremate.lms.repository.GuideConfirmationRepository;
import com.caremate.member.entity.Member;
import com.caremate.member.entity.Role;
import com.caremate.member.repository.MemberRepository;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminLmsService {

    private final MemberRepository memberRepository;
    private final RepairShopRepository repairShopRepository;
    private final GuideConfirmationRepository guideConfirmationRepository;

    public PageResponse<LmsShopStatusResponse> getLmsStatus(String keyword, Pageable pageable) {
        Page<Member> memberPage = (keyword == null || keyword.isBlank())
                ? memberRepository.findByRole(Role.REPAIR_SHOP, pageable)
                : memberRepository.findByRoleAndNameContaining(Role.REPAIR_SHOP, keyword, pageable);

        List<Long> memberIds = memberPage.getContent().stream()
                .map(Member::getId)
                .toList();

        Map<Long, List<GuideConfirmation>> confirmsMap = guideConfirmationRepository
                .findAllByMemberIdIn(memberIds).stream()
                .collect(Collectors.groupingBy(GuideConfirmation::getMemberId));

        Map<Long, String> shopNameMap = repairShopRepository
                .findAllByMemberIdIn(memberIds).stream()
                .collect(Collectors.toMap(
                        shop -> shop.getMemberId(),
                        shop -> shop.getShopName()
                ));

        return PageResponse.of(memberPage.map(member ->
                LmsShopStatusResponse.of(
                        member,
                        shopNameMap.get(member.getId()),
                        confirmsMap.getOrDefault(member.getId(), List.of())
                )
        ));
    }

    @Transactional
    public void deleteGuide(Long memberId, String guideTypeStr) {
        memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        GuideType guideType;
        try {
            guideType = GuideType.valueOf(guideTypeStr);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "guideType은 REPAIR_REPORT_GUIDE 또는 PLATFORM_PROCESS_GUIDE 여야 합니다.");
        }
        guideConfirmationRepository.deleteByMemberIdAndGuideType(memberId, guideType);
    }

    @Transactional
    public void deleteAllGuides(Long memberId) {
        memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        guideConfirmationRepository.deleteByMemberId(memberId);
    }
}
