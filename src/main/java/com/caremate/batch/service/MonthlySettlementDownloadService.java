package com.caremate.batch.service;

import com.caremate.batch.entity.MonthlySettlement;
import com.caremate.batch.repository.MonthlySettlementRepository;
import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
@RequiredArgsConstructor
public class MonthlySettlementDownloadService {

    private final MonthlySettlementRepository monthlySettlementRepository;
    private final RepairShopRepository repairShopRepository;

    @Transactional(readOnly = true)
    public byte[] downloadExcel(Long memberId, String settlementMonth) {

        // 1. 본인 수리점 확인
        Long repairShopId = repairShopRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND))
                .getId();

        // 2. 특정 월 정산 조회
        MonthlySettlement settlement = monthlySettlementRepository
                .findByRepairShopIdAndSettlementMonth(repairShopId, settlementMonth)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        // 3. Excel 생성
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(settlementMonth + " 정산 리포트");

            // 헤더 스타일
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // 헤더 행
            Row headerRow = sheet.createRow(0);
            String[] headers = {"정산 연월", "월 결제 완료 건수", "월 누적 매출 총액(원)", "월 예상 환급 총합(원)", "집계 생성 일시"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.autoSizeColumn(i);
            }

            // 데이터 행
            Row dataRow = sheet.createRow(1);
            dataRow.createCell(0).setCellValue(settlement.getSettlementMonth());
            dataRow.createCell(1).setCellValue(settlement.getOrderCount());
            dataRow.createCell(2).setCellValue(settlement.getTotalPaymentAmount());
            dataRow.createCell(3).setCellValue(settlement.getTotalExpectedRefundAmount());
            dataRow.createCell(4).setCellValue(settlement.getCreatedAt().toString());

            // 컬럼 너비 자동 조정
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            // byte[] 변환
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();

        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
    }
}
