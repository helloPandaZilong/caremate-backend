package com.caremate.audit.repository;

import com.caremate.audit.entity.DlqEntry;
import com.caremate.audit.entity.DlqStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface DlqEntryRepository extends MongoRepository<DlqEntry, String> {

    // 청구 패킷 생성 요청건이 있는지 확인
    Optional<DlqEntry> findByDlqId(String dlqId);

    // 청구 패킷 생성의 기반이 되는 주문번호 있는지 확인
    Optional<DlqEntry> findByRepairOrderId(Long repairOrderId);

    // 청구 패킷 생성 요청 기록 페이징 조회
    Page<DlqEntry> findAllByOrderByFirstFailedAtDesc(Pageable pageable);

    // 청구 상태(성공/실패)에 따른 필터링 조회
    Page<DlqEntry> findByStatusOrderByFirstFailedAtDesc(DlqStatus status, Pageable pageable);

    // 여러개의 상태 중 하나라도 일치하는 데이터 조회
    List<DlqEntry> findByStatusIn(List<DlqStatus> statuses);

    // 특정 상태(실패)의 횟수 조회
    long countByStatus(DlqStatus status);

    // 대시보드 — 이상 징후 최신 3건 (DLQ 활성 상태)
    List<DlqEntry> findTop3ByStatusInOrderByLastFailedAtDesc(List<DlqStatus> statuses);
}
