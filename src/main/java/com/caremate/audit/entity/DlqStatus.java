package com.caremate.audit.entity;

public enum DlqStatus {
    PENDING,   // 처리 대기 중
    RETRYING,  // 재시도 진행 중
    RESOLVED,  // 해결됨 (재시도 성공)
    DEAD       // 최대 재시도 횟수 초과, 수동 처리 필요
}
