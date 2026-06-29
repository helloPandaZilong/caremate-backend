package com.caremate.repair.service;

import com.caremate.repair.dto.ReportFeedbackRequest;
import com.caremate.repair.entity.AiParseLog;
import com.caremate.repair.repository.AiParseLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiParseLogService {

    private final AiParseLogRepository aiParseLogRepository;

    // 비교할 필드 목록
    private static final List<String> TRACKED_FIELDS = List.of(
            "diagnosis", "repairResult", "warranty", "laborCost", "remarks"
    );

    /**
     * AI 파싱 피드백 저장.
     * aiDraft(x)와 finalData(y)를 비교해 보정된 필드를 자동으로 계산한다.
     */
    public void saveFeedback(Long shopMemberId, ReportFeedbackRequest req) {
        // AI를 사용하지 않은 수동 작성 케이스는 비교 대상이 없으므로 저장하지 않음
        if (req.aiDraft() == null) return;

        try {
            List<String> correctedFields = detectCorrectedFields(req.aiDraft(), req.finalData());

            aiParseLogRepository.save(AiParseLog.builder()
                    .orderId(req.orderId())
                    .shopMemberId(shopMemberId)
                    .aiDraft(req.aiDraft())
                    .finalData(req.finalData())
                    .correctedFields(correctedFields)
                    .createdAt(LocalDateTime.now())
                    .build());

            if (!correctedFields.isEmpty()) {
                log.info("[AiParseLog] orderId={} 보정 필드: {}", req.orderId(), correctedFields);
            }
        } catch (Exception e) {
            // 피드백 저장 실패가 수리 완료 흐름에 영향을 주면 안 됨
            log.warn("[AiParseLog] 저장 실패: {}", e.getMessage());
        }
    }

    /**
     * aiDraft와 finalData를 비교해 값이 다른 필드명 목록 반환.
     * repairRows는 항목 수나 금액이 다른 경우만 보정으로 판단.
     */
    private List<String> detectCorrectedFields(Map<String, Object> aiDraft, Map<String, Object> finalData) {
        List<String> corrected = new ArrayList<>();

        // 단순 스칼라 필드 비교
        for (String field : TRACKED_FIELDS) {
            Object aiVal = aiDraft.get(field);
            Object finalVal = finalData.get(field);
            if (!Objects.equals(String.valueOf(aiVal), String.valueOf(finalVal))) {
                corrected.add(field);
            }
        }

        // repairRows — 직렬화된 값 단순 비교
        Object aiRows = aiDraft.get("repairRows");
        Object finalRows = finalData.get("repairRows");
        if (!Objects.equals(String.valueOf(aiRows), String.valueOf(finalRows))) {
            corrected.add("repairRows");
        }

        return corrected;
    }
}
