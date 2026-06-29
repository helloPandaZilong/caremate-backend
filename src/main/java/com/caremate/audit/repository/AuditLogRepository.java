package com.caremate.audit.repository;

import com.caremate.audit.entity.AuditLog;
import com.caremate.audit.entity.AuditStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuditLogRepository extends MongoRepository<AuditLog, String> {

    // 패키지 요청 기록 생성일자 기준으로 전체 내림차순 조회
    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    // 패키지 요청 기록 생성일자 기준으로 상태(성공/실패)별 내림차순 조회
    Page<AuditLog> findByStatusOrderByCreatedAtDesc(AuditStatus status, Pageable pageable);
}
