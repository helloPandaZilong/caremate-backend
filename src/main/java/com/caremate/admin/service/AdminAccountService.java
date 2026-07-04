package com.caremate.admin.service;

import com.caremate.admin.dto.MemberSummaryResponse;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.response.PageResponse;
import com.caremate.member.entity.Member;
import com.caremate.member.entity.Role;
import com.caremate.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminAccountService {

    private final MemberRepository memberRepository;

    /**
     * 고객(CUSTOMER) 목록 조회 (페이징, 이름 키워드 검색).
     */
    public PageResponse<MemberSummaryResponse> getCustomers(String keyword, Pageable pageable) {
        var page = (keyword == null || keyword.isBlank())
                ? memberRepository.findByRole(Role.CUSTOMER, pageable)
                : memberRepository.findByRoleAndNameContaining(Role.CUSTOMER, keyword, pageable);
        return PageResponse.of(page.map(MemberSummaryResponse::from));
    }

    /**
     * 수리점(REPAIR_SHOP) 회원 목록 조회 (페이징, 이름 키워드 검색).
     *
     * 승인 대기(INACTIVE)·활성(ACTIVE)·차단(BLOCKED) 상태를 모두 포함하며,
     * 승인 대기 건은 차단 버튼을 비활성화해 프론트에서 처리한다.
     */
    public PageResponse<MemberSummaryResponse> getShops(String keyword, Pageable pageable) {
        var page = (keyword == null || keyword.isBlank())
                ? memberRepository.findByRole(Role.REPAIR_SHOP, pageable)
                : memberRepository.findByRoleAndNameContaining(Role.REPAIR_SHOP, keyword, pageable);
        return PageResponse.of(page.map(MemberSummaryResponse::from));
    }

    /**
     * 회원 단건 조회. 고객·수리점 상세 화면 공통 사용.
     */
    public MemberSummaryResponse getMember(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        return MemberSummaryResponse.from(member);
    }

    /**
     * 회원 차단/해제 토글.
     *
     * BLOCKED 상태이면 ACTIVE로 해제하고, 그 외 상태이면 BLOCKED로 차단한다.
     * expectedRole과 실제 대상의 역할이 다르면 거부한다 — /customers/{id}/block 으로
     * 수리점을, /shops/{id}/block 으로 고객을 차단하는 등의 교차 오용을 차단하기 위함이다.
     *
     * @param memberId     대상 회원 PK (고객 또는 수리점)
     * @param expectedRole 호출 엔드포인트가 기대하는 역할 (CUSTOMER 또는 REPAIR_SHOP)
     * @return 변경 후 상태 문자열 ("ACTIVE" | "BLOCKED")
     */
    @Transactional
    public String toggleBlock(Long memberId, Role expectedRole) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (member.getRole() == Role.ADMIN) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "관리자 계정은 차단할 수 없습니다.");
        }

        if (member.getRole() != expectedRole) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }

        if (member.isBlocked()) {
            member.unblock();
            return "ACTIVE";
        } else {
            member.block();
            return "BLOCKED";
        }
    }
}
