package com.caremate.audit.entity;

public enum IntegrityStatus {
    PENDING,   // 스캔됨, 아직 검증 안 됨
    VERIFIED,  // 검증 완료 — 해시 일치
    TAMPERED   // 검증 완료 — 해시 불일치 (위변조 의심)
}
