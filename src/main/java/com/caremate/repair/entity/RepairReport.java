package com.caremate.repair.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 임시 엔티티 — 담당자의 실제 엔티티 공유 시 교체
 */
@Entity
@Table(name = "repair_reports")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RepairReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "repair_order_id", nullable = false, unique = true)
    private Long repairOrderId;

    @Column(name = "parts_cost", nullable = false)
    private int partsCost;

    @Column(name = "labor_cost", nullable = false)
    private int laborCost;

    @Column(name = "total_repair_cost", nullable = false)
    private int totalRepairCost;

    @Column(name = "trouble_description", nullable = false, columnDefinition = "TEXT")
    private String troubleDescription;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
