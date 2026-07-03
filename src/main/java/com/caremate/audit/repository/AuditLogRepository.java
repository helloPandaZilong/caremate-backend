package com.caremate.audit.repository;

import com.caremate.audit.entity.AuditLog;
import com.caremate.audit.entity.AuditStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AuditLogRepository extends MongoRepository<AuditLog, String> {

    // 패키지 요청 기록 생성일자 기준으로 전체 내림차순 조회
    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    // 패키지 요청 기록 생성일자 기준으로 상태(성공/실패)별 내림차순 조회
    Page<AuditLog> findByStatusOrderByCreatedAtDesc(AuditStatus status, Pageable pageable);

    // 대시보드 — 청구 패키지 성공률 산출용
    long countByStatus(AuditStatus status);

    // 대시보드 — 월별 청구 패킷 현황 차트용 (특정 시점 이후 오름차순)
    List<AuditLog> findByCreatedAtAfterOrderByCreatedAtAsc(LocalDateTime from);
}
