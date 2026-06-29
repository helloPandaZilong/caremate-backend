package com.caremate.repair.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * AI 파싱 피드백 로그 — MongoDB caremate_audit.ai_parse_logs
 *
 * AI가 파싱한 원본(aiDraft)과 수리점이 최종 제출한 값(finalData)을 함께 저장.
 * 자주 보정되는 필드를 집계하여 프롬프트 개선에 활용한다.
 */
@Document(collection = "ai_parse_logs")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiParseLog {

    @Id
    private String id;

    /** 수리 주문 ID */
    @Indexed
    private Long orderId;

    /** 수리점 회원 ID */
    @Indexed
    private Long shopMemberId;

    /** AI가 파싱한 원본 결과 (x) */
    private Map<String, Object> aiDraft;

    /** 수리점이 최종 제출한 값 (y) */
    private Map<String, Object> finalData;

    /**
     * 보정된 필드 목록.
     * aiDraft와 finalData 비교 후 값이 다른 필드명만 저장.
     * ex) ["laborCost", "warranty", "diagnosis"]
     */
    private List<String> correctedFields;

    private LocalDateTime createdAt;
}
