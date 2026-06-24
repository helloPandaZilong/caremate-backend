package com.caremate.batch.service;

import com.caremate.batch.dto.MonthlySettlementResponse;
import com.caremate.batch.repository.MonthlySettlementRepository;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MonthlySettlementDetailService {

    private final MonthlySettlementRepository monthlySettlementRepository;
    private final RepairShopRepository repairShopRepository;

    @Transactional(readOnly = true)
    public MonthlySettlementResponse getSettlementDetail(Long memberId, String settlementMonth) {

        // 1. memberId로 본인 수리점 확인
        Long repairShopId = repairShopRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND))
                .getId();

        // 2. 특정 월 정산 조회 (본인 수리점 + 연월 기준)
        return monthlySettlementRepository
                .findByRepairShopIdAndSettlementMonth(repairShopId, settlementMonth)
                .map(MonthlySettlementResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
    }
}
