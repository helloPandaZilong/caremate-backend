package com.caremate.batch.service;

import com.caremate.batch.dto.AdminSettlementStatsResponse;
import com.caremate.batch.repository.MonthlySettlementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminSettlementService {

    private final MonthlySettlementRepository monthlySettlementRepository;

    /**
     * 관리자 정산 통계
     * - yearMonth 있으면 해당 월 전체 수리점 정산 조회
     * - yearMonth 없으면 전체 정산 목록 조회
     */
    @Transactional(readOnly = true)
    public List<AdminSettlementStatsResponse> getMonthlyStats(String yearMonth) {
        if (yearMonth != null && !yearMonth.isBlank()) {
            return monthlySettlementRepository
                    .findBySettlementMonth(yearMonth)
                    .stream()
                    .map(AdminSettlementStatsResponse::from)
                    .toList();
        }
        return monthlySettlementRepository.findAll()
                .stream()
                .map(AdminSettlementStatsResponse::from)
                .toList();
    }
}
