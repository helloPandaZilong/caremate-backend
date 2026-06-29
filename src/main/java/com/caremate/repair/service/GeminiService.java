package com.caremate.repair.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Google Gemini API 연동 서비스.
 * 수리 파일에서 추출한 텍스트를 전달하면 정형화된 JSON을 반환한다.
 */
@Slf4j
@Service
public class GeminiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String SYSTEM_PROMPT = """
            당신은 스마트폰 수리점의 수리 결과 문서를 분석하는 AI입니다.
            아래 수리 기록 데이터를 분석하여 반드시 JSON 객체 하나만 반환하세요.
            배열이 아닌 단일 객체여야 합니다. 설명 텍스트는 절대 포함하지 마세요.
            파일에 여러 수리 기록이 있는 경우 가장 최근(마지막) 기록 하나를 기준으로 작성하세요.

            반환 JSON 스키마:
            {
              "diagnosis": "고장 진단 결과 (전문적인 문장으로 작성)",
              "repairRows": [
                { "item": "수리 항목", "part": "부품명", "qty": 1, "unitPrice": 0 }
              ],
              "repairResult": "success | partial | fail",
              "warranty": "없음 | 1개월 | 3개월 | 6개월 | 1년",
              "laborCost": 0,
              "remarks": "특이사항 또는 고객 전달 사항"
            }

            주의사항:
            - unitPrice, laborCost는 숫자(원 단위)로만 입력
            - 파일에 명시되지 않은 금액은 0으로 두고 절대 임의로 채우지 말 것
            - repairResult는 수리 완료 여부로 판단: 완료→success, 부분→partial, 불가→fail
            - warranty가 명시되지 않으면 "3개월"로 기본 설정
            """;

    /**
     * 파일에서 추출한 텍스트를 Gemini에 전달하여 정형 JSON 반환.
     */
    public String parseRepairData(String fileText,
                                   String customerName, String deviceModel, String damageDesc) {
        StringBuilder context = new StringBuilder();
        if (customerName != null || deviceModel != null || damageDesc != null) {
            context.append("\n\n현재 접수 건 정보 (파일에 여러 건이 있을 경우 이 고객의 수리 기록을 우선 추출하세요):");
            if (customerName != null) context.append("\n- 고객명: ").append(customerName);
            if (deviceModel  != null) context.append("\n- 기기: ").append(deviceModel);
            if (damageDesc   != null) context.append("\n- 접수 증상: ").append(damageDesc);
        }
        String prompt = SYSTEM_PROMPT + context + "\n\n수리 기록 데이터:\n" + fileText;

        Map<String, Object> requestBody = Map.of(
                "contents", new Object[]{
                        Map.of("parts", new Object[]{
                                Map.of("text", prompt)
                        })
                },
                "generationConfig", Map.of(
                        "temperature", 0.1,
                        "responseMimeType", "application/json"
                )
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String urlWithKey = apiUrl + "?key=" + apiKey;
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(urlWithKey, entity, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode parts = root.path("candidates").get(0).path("content").path("parts");
            // thinking 모델(gemini-2.5-flash 등)은 thought 파트를 건너뛰고 실제 응답 파트를 찾는다
            String responseText = "";
            for (JsonNode part : parts) {
                if (!part.path("thought").asBoolean(false)) {
                    responseText = part.path("text").asText();
                    break;
                }
            }
            log.info("[GeminiService] response: {}", responseText);
            return responseText;
        } catch (Exception e) {
            log.error("[GeminiService] API 호출 실패: {}", e.getMessage());
            throw new RuntimeException("AI 분석 중 오류가 발생했습니다.", e);
        }
    }
}
