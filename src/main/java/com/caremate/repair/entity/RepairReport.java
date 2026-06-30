package com.caremate.repair.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "repair_reports")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class RepairReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "repair_order_id", nullable = false, unique = true)
    private Long repairOrderId;

    @Column(name = "trouble_description", nullable = false, columnDefinition = "TEXT")
    private String troubleDescription;

    /** 수리 항목 상세 [{item, part, qty, unitPrice}] */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "repair_rows", columnDefinition = "JSON")
    private List<RepairRowItem> repairRows;

    @Column(name = "parts_cost", nullable = false)
    private int partsCost;

    @Column(name = "labor_cost", nullable = false)
    private int laborCost;

    @Column(name = "total_repair_cost", nullable = false)
    private int totalRepairCost;

    /** success / partial / fail */
    @Column(name = "repair_result", nullable = false, length = 20)
    private String repairResult;

    @Column(name = "warranty", nullable = false, length = 20)
    private String warranty;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public void update(String troubleDescription, List<RepairRowItem> repairRows,
                       int partsCost, int laborCost, int totalRepairCost,
                       String repairResult, String warranty, String remarks) {
        this.troubleDescription = troubleDescription;
        this.repairRows         = repairRows;
        this.partsCost          = partsCost;
        this.laborCost          = laborCost;
        this.totalRepairCost    = totalRepairCost;
        this.repairResult       = repairResult;
        this.warranty           = warranty;
        this.remarks            = remarks;
        this.updatedAt          = LocalDateTime.now();
    }

    /** 수리 항목 한 행 */
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RepairRowItem {
        private String item;
        private String part;
        private int    qty;
        private int    unitPrice;
    }
}
