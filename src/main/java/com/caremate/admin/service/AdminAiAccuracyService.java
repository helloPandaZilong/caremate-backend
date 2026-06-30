package com.caremate.admin.service;

import com.caremate.admin.dto.AiAccuracyStatsResponse;
import com.caremate.repair.entity.AiParseLog;
import com.caremate.repair.repository.AiParseLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminAiAccuracyService {

    private final AiParseLogRepository aiParseLogRepository;

    private static final List<String> TRACKED_FIELDS = List.of(
            "diagnosis", "repairRows", "repairResult", "warranty", "laborCost", "remarks"
    );

    public AiAccuracyStatsResponse getStats() {
        List<AiParseLog> all = aiParseLogRepository.findAll(
                Sort.by(Sort.Direction.DESC, "createdAt"));

        long total = all.size();
        if (total == 0) {
            return new AiAccuracyStatsResponse(0, 0, 100.0,
                    emptyFieldMap(), emptyRateMap(), List.of());
        }

        // 무보정 건수
        long noCorrection = all.stream()
                .filter(log -> log.getCorrectedFields() == null || log.getCorrectedFields().isEmpty())
                .count();

        double accuracyRate = Math.round((double) noCorrection / total * 1000.0) / 10.0;

        // 필드별 보정 횟수
        Map<String, Long> fieldCounts = new LinkedHashMap<>();
        for (String field : TRACKED_FIELDS) {
            long count = all.stream()
                    .filter(log -> log.getCorrectedFields() != null
                            && log.getCorrectedFields().contains(field))
                    .count();
            fieldCounts.put(field, count);
        }

        // 필드별 보정률
        Map<String, Double> fieldRates = new LinkedHashMap<>();
        for (String field : TRACKED_FIELDS) {
            double rate = Math.round((double) fieldCounts.get(field) / total * 1000.0) / 10.0;
            fieldRates.put(field, rate);
        }

        // 최근 20건
        List<AiAccuracyStatsResponse.RecentLog> recentLogs = all.stream()
                .limit(20)
                .map(log -> new AiAccuracyStatsResponse.RecentLog(
                        log.getId(),
                        log.getOrderId(),
                        log.getCorrectedFields(),
                        log.getCreatedAt()))
                .toList();

        return new AiAccuracyStatsResponse(total, noCorrection, accuracyRate,
                fieldCounts, fieldRates, recentLogs);
    }

    private Map<String, Long> emptyFieldMap() {
        Map<String, Long> map = new LinkedHashMap<>();
        TRACKED_FIELDS.forEach(f -> map.put(f, 0L));
        return map;
    }

    private Map<String, Double> emptyRateMap() {
        Map<String, Double> map = new LinkedHashMap<>();
        TRACKED_FIELDS.forEach(f -> map.put(f, 0.0));
        return map;
    }
}
