package com.caremate.audit.repository;

import com.caremate.audit.entity.IntegrityStatus;
import com.caremate.audit.entity.PaymentIntegrityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentIntegrityLogRepository extends MongoRepository<PaymentIntegrityLog, String> {

    // 결제 ID 존재하는지 확인
    Optional<PaymentIntegrityLog> findByPaymentId(Long paymentId);

    // 결제완료 건 스캔시 기준으로 내림차순 전체 조회
    Page<PaymentIntegrityLog> findAllByOrderByScannedAtDesc(Pageable pageable);

    // 결제완료 건 스캔시 기준으로 상태별(미검증/정상/위변조 의심) 내림차순 조회
    Page<PaymentIntegrityLog> findByStatusOrderByScannedAtDesc(IntegrityStatus status, Pageable pageable);

    // 상태별(미검증/정상/위변조 의심) 갯수 조회
    long countByStatus(IntegrityStatus status);

    // 대시보드 — 이상 징후 최신 3건 (결제 무결성 위반)
    List<PaymentIntegrityLog> findTop3ByStatusOrderByVerifiedAtDesc(IntegrityStatus status);
}
