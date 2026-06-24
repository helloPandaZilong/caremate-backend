package com.caremate.settlement.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 기능 1 — 결제 후 정산 엔진 트리거 + insurance_claims 산출 + expected_refund 반환.
 *
 * settlement_engine_logs — 정산 엔진 실행 로그.
 *
 * PAYMENT_COMPLETED 전이 시 1회 트리거되어 입력/산출 스냅샷을 기록한다.
 * 재실행 시 새 레코드를 추가하고 기존 산출값은 운영자 재산출로만 갱신(append-only 성격).
 */
@Entity
@Table(name = "settlement_engine_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SettlementEngineLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** FK(repair_orders.id) */
    @Column(name = "repair_order_id", nullable = false)
    private Long repairOrderId;

    @Column(name = "executed_at", nullable = false)
    private LocalDateTime executedAt;

    /** 입력 스냅샷(JSON 문자열) */
    @Lob
    @Column(name = "input_snapshot", nullable = false, columnDefinition = "TEXT")
    private String inputSnapshot;

    /** 산출 스냅샷(JSON 문자열) */
    @Lob
    @Column(name = "output_snapshot", nullable = false, columnDefinition = "TEXT")
    private String outputSnapshot;

    /** SUCCESS / FAILED */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LogStatus status;

    @Builder
    private SettlementEngineLog(Long repairOrderId, String inputSnapshot,
                                String outputSnapshot, LogStatus status) {
        this.repairOrderId = repairOrderId;
        this.inputSnapshot = inputSnapshot;
        this.outputSnapshot = outputSnapshot;
        this.status = status;
        this.executedAt = LocalDateTime.now();
    }

    public static SettlementEngineLog success(Long repairOrderId, String input, String output) {
        return SettlementEngineLog.builder()
                .repairOrderId(repairOrderId)
                .inputSnapshot(input)
                .outputSnapshot(output)
                .status(LogStatus.SUCCESS)
                .build();
    }

    public static SettlementEngineLog failed(Long repairOrderId, String input, String errorOutput) {
        return SettlementEngineLog.builder()
                .repairOrderId(repairOrderId)
                .inputSnapshot(input)
                .outputSnapshot(errorOutput)
                .status(LogStatus.FAILED)
                .build();
    }

    public enum LogStatus {
        SUCCESS, FAILED
    }
}