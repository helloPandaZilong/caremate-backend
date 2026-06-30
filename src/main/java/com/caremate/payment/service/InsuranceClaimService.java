package com.caremate.payment.service;

import com.caremate.payment.dto.CustomerInsuranceClaimResponse;
import com.caremate.settlement.repository.InsuranceClaimRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InsuranceClaimService {

    private final InsuranceClaimRepository insuranceClaimRepository;

    @Transactional(readOnly = true)
    public Page<CustomerInsuranceClaimResponse> getMyClaimsPage(Long memberId, Pageable pageable) {
        return insuranceClaimRepository.findByMemberId(memberId, pageable)
                .map(CustomerInsuranceClaimResponse::from);
    }
}
