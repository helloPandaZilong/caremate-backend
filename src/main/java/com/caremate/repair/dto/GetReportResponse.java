package com.caremate.repair.dto;

import com.caremate.repair.entity.RepairReport.RepairRowItem;

import java.util.List;

public record GetReportResponse(
        Long id,
        String troubleDescription,
        List<RepairRowItem> repairRows,
        int partsCost,
        int laborCost,
        int totalRepairCost,
        String repairResult,
        String warranty,
        String remarks
) {}
