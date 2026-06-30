package com.caremate.repair.service;

import com.opencsv.CSVReader;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 업로드된 Excel / CSV 파일을 읽어 텍스트 테이블로 변환한다.
 * 변환된 텍스트는 GeminiService로 전달되어 AI 파싱에 사용된다.
 */
@Slf4j
@Service
public class RepairFileParserService {

    /**
     * MultipartFile(Excel 또는 CSV)을 읽어 탭 구분 텍스트로 반환.
     */
    public String parse(MultipartFile file) {
        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "";

        try {
            if (filename.endsWith(".xlsx") || filename.endsWith(".xls")) {
                return parseExcel(file);
            } else if (filename.endsWith(".csv")) {
                return parseCsv(file);
            } else {
                throw new IllegalArgumentException("지원하지 않는 파일 형식입니다. xlsx, xls, csv만 가능합니다.");
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("[RepairFileParser] 파일 파싱 실패: {}", e.getMessage());
            throw new RuntimeException("파일을 읽는 중 오류가 발생했습니다.", e);
        }
    }

    private String parseExcel(MultipartFile file) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            for (Row row : sheet) {
                List<String> cells = new ArrayList<>();
                for (Cell cell : row) {
                    cells.add(getCellValue(cell));
                }
                sb.append(String.join("\t", cells)).append("\n");
            }
        }
        return sb.toString().trim();
    }

    private String parseCsv(MultipartFile file) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (CSVReader reader = new CSVReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String[] line;
            while ((line = reader.readNext()) != null) {
                sb.append(String.join("\t", line)).append("\n");
            }
        }
        return sb.toString().trim();
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING  -> cell.getStringCellValue().trim();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? cell.getLocalDateTimeCellValue().toString()
                    : String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> cell.getCachedFormulaResultType() == CellType.NUMERIC
                    ? String.valueOf((long) cell.getNumericCellValue())
                    : cell.getStringCellValue();
            default -> "";
        };
    }
}
