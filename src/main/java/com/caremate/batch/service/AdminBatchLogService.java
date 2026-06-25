package com.caremate.batch.service;

import com.caremate.batch.dto.BatchExecutionLogResponse;
import com.caremate.batch.repository.BatchExecutionLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminBatchLogService {

    private final BatchExecutionLogRepository batchExecutionLogRepository;

    /**
     * 배치 실행 로그 전체 조회 (최신순)
     */
    @Transactional(readOnly = true)
    public List<BatchExecutionLogResponse> getBatchLogs() {
        return batchExecutionLogRepository.findAllByOrderByExecutedAtDesc()
                .stream()
                .map(BatchExecutionLogResponse::from)
                .toList();
    }
}
