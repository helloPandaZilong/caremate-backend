package com.caremate.batch.repository;

import com.caremate.batch.entity.BatchExecutionLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BatchExecutionLogRepository extends JpaRepository<BatchExecutionLog, Long> {

    // 동일 연월 SUCCESS 레코드 존재 여부 확인 (중복 실행 방지)
    boolean existsBySettlementMonthAndStatus(String settlementMonth, String status);

    // 특정 연월 배치 로그 조회 (동일 연월에 재실행으로 여러 건이 쌓일 수 있으므로 최신 1건만)
    Optional<BatchExecutionLog> findTopBySettlementMonthOrderByExecutedAtDesc(String settlementMonth);

    // 전체 배치 로그 최신순 조회 (관리자 로그 화면)
    List<BatchExecutionLog> findAllByOrderByExecutedAtDesc();

    // 대시보드 — 이상 징후 최신 3건 (배치 정산 실패)
    List<BatchExecutionLog> findTop3ByStatusInOrderByExecutedAtDesc(List<String> statuses);
}
