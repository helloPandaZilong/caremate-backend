package com.caremate.batch.service;

import com.caremate.batch.dto.AdminShopSettlementDetailResponse;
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
public class AdminShopSettlementService {

    private final MonthlySettlementRepository monthlySettlementRepository;
    private final RepairShopRepository repairShopRepository;

    /**
     * 수리점 월 정산 상세 조회
     * - shopId 존재 여부 먼저 확인
     * - 해당 수리점의 전체 월별 정산 목록 반환 (최신순)
     */
    @Transactional(readOnly = true)
    public List<AdminShopSettlementDetailResponse> getShopSettlements(Long shopId) {

        // 수리점 존재 여부 확인
        repairShopRepository.findById(shopId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        return monthlySettlementRepository
                .findByRepairShopIdOrderBySettlementMonthDesc(shopId)
                .stream()
                .map(AdminShopSettlementDetailResponse::from)
                .toList();
    }
}
