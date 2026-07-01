package com.caremate.batch.service;

import com.caremate.batch.dto.BatchRunRequest;
import com.caremate.batch.dto.BatchRunResponse;
import com.caremate.batch.job.MonthlySettlementBatchJob;
import com.caremate.batch.repository.BatchExecutionLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminBatchService {

    private final MonthlySettlementBatchJob monthlySettlementBatchJob;
    private final BatchExecutionLogRepository batchExecutionLogRepository;

    /**
     * 배치 수동 재실행
     * - 동일 연월 SUCCESS 레코드 존재 시 409
     * - MonthlySettlementBatchJob.execute() 공용 메서드 호출
     */
    public BatchRunResponse runBatch(BatchRunRequest request) {
        String settlementMonth = request.getSettlementMonth();

        log.info("[배치 수동 재실행] 요청 — settlementMonth={}", settlementMonth);

        try {
            monthlySettlementBatchJob.execute(settlementMonth);

            // 배치 완료 후 최신 로그에서 status 조회 (동일 연월 재실행 시 여러 건일 수 있으므로 최신 1건)
            String status = batchExecutionLogRepository
                    .findTopBySettlementMonthOrderByExecutedAtDesc(settlementMonth)
                    .map(log -> log.getStatus())
                    .orElse("SUCCESS");

            return BatchRunResponse.builder()
                    .settlementMonth(settlementMonth)
                    .status(status)
                    .message(settlementMonth + " 배치가 완료되었습니다.")
                    .build();

        } catch (IllegalStateException e) {
            // 중복 실행 방지
            return BatchRunResponse.builder()
                    .settlementMonth(settlementMonth)
                    .status("SKIPPED")
                    .message(e.getMessage())
                    .build();
        } catch (Exception e) {
            log.error("[배치 수동 재실행] 실패 — settlementMonth={}, error={}", settlementMonth, e.getMessage());
            return BatchRunResponse.builder()
                    .settlementMonth(settlementMonth)
                    .status("FAILED")
                    .message("배치 실행 중 오류가 발생했습니다: " + e.getMessage())
                    .build();
        }
    }
}
