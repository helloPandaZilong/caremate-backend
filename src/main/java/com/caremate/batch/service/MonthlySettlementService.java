package com.caremate.batch.service;

import com.caremate.batch.dto.MonthlySettlementResponse;
import com.caremate.batch.repository.MonthlySettlementRepository;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MonthlySettlementService {

    private final MonthlySettlementRepository monthlySettlementRepository;
    private final RepairShopRepository repairShopRepository;

    @Transactional(readOnly = true)
    public List<MonthlySettlementResponse> getMySettlements(Long memberId) {

        // 1. memberId로 수리점 조회 (본인 수리점 확인)
        Long repairShopId = repairShopRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND))
                .getId();

        // 2. 수리점 월별 정산 목록 조회 (최신순)
        return monthlySettlementRepository
                .findByRepairShopIdOrderBySettlementMonthDesc(repairShopId)
                .stream()
                .map(MonthlySettlementResponse::from)
                .toList();
    }
}
