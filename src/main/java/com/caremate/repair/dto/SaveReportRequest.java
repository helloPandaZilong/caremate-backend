package com.caremate.repair.dto;

import com.caremate.repair.entity.RepairReport.RepairRowItem;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
public class SaveReportRequest {

    private String troubleDescription;
    private List<RepairRowItem> repairRows;
    private int partsCost;
    private int laborCost;
    private int totalRepairCost;
    /** success / partial / fail */
    private String repairResult;
    private String warranty;
    private String remarks;
}
