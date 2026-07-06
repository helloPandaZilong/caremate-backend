package com.caremate.repair.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import org.springframework.web.multipart.MultipartFile;

import java.util.Base64;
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
            파일에 여러 접수 건(수리 주문)이 있는 경우, 참고 고객명과 기기명이 모두 일치하는 행을 추출하세요. 고객명만 제공된 경우 고객명이 일치하는 행을 추출하세요. 일치하는 행이 없으면 customerName을 null로 반환하세요.
            단, 해당 접수 건에 교체 부품이 여러 개인 경우 모두 repairRows 배열에 포함해야 합니다. 행 하나가 아니라 접수 건 전체를 기준으로 하세요.

            반환 JSON 스키마:
            {
              "customerName": "파일에서 추출한 고객 이름 (없으면 null)",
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
            - customerName은 반드시 파일 내용에서만 추출하고, 참고 정보로 제공된 고객명을 그대로 사용하지 말 것
            - 파일에 고객명이 없으면 customerName은 반드시 null로 설정
            """;

    /**
     * 파일에서 추출한 텍스트를 Gemini에 전달하여 정형 JSON 반환.
     */
    public String parseRepairData(String fileText,
                                   String customerName, String deviceModel, String damageDesc) {
        log.info("[GeminiService] parseRepairData 호출 — 텍스트 {}자, 고객: {}, 기기: {}",
                fileText.length(), customerName, deviceModel);

        StringBuilder context = new StringBuilder();
        if (customerName != null || deviceModel != null || damageDesc != null) {
            context.append("\n\n현재 접수 건 참고 정보 (파일에 여러 건이 있을 경우 고객명과 기기명을 함께 사용하여 해당 건을 추출하세요. 고객명이 같더라도 기기명이 다르면 다른 접수 건입니다):");
            if (customerName != null) context.append("\n- 매칭 기준 고객명: ").append(customerName);
            if (deviceModel  != null) context.append("\n- 매칭 기준 기기명(고객명과 기기명이 모두 일치하는 행을 추출할 것): ").append(deviceModel);
            if (damageDesc   != null) context.append("\n- 고객 접수 증상(고객 자가 기술이므로 수리 기록 파일과 불일치 시 파일 내용을 우선하고, diagnosis 작성 시 보조 참고로만 활용): ").append(damageDesc);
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

        int maxRetries = 3;
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                log.info("[GeminiService] API 호출 시도 ({}/{})", attempt, maxRetries);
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
                log.info("[GeminiService] parseRepairData 성공 ({}/{}) — 응답 {}자", attempt, maxRetries, responseText.length());
                return responseText;
            } catch (org.springframework.web.client.HttpServerErrorException e) {
                if (e.getStatusCode().value() == 503 && attempt < maxRetries) {
                    long delay = 2000L * attempt;
                    log.warn("[GeminiService] 503 응답 — {}초 후 재시도 ({}/{}) | body: {}",
                            delay / 1000, attempt, maxRetries, e.getResponseBodyAsString());
                    try { Thread.sleep(delay); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
                } else {
                    log.error("[GeminiService] API 오류 — status: {}, body: {}, 고객: {}, 기기: {}",
                            e.getStatusCode(), e.getResponseBodyAsString(), customerName, deviceModel, e);
                    throw new RuntimeException("AI 분석 중 오류가 발생했습니다.", e);
                }
            } catch (Exception e) {
                log.error("[GeminiService] API 호출 실패 ({}/{}) — 고객: {}, 기기: {}, 텍스트 {}자, 원인: {}",
                        attempt, maxRetries, customerName, deviceModel, fileText.length(), e.getMessage(), e);
                throw new RuntimeException("AI 분석 중 오류가 발생했습니다.", e);
            }
        }
        log.error("[GeminiService] 최대 재시도 초과 — 고객: {}, 기기: {}", customerName, deviceModel);
        throw new RuntimeException("AI 서비스가 일시적으로 불안정합니다. 잠시 후 다시 시도해주세요.");
    }

    /**
     * 고객이 업로드한 파손 이미지를 Gemini Vision으로 분석하여 진단 텍스트를 반환.
     */
    public String diagnoseImage(MultipartFile imageFile) {
        log.info("[GeminiService] diagnoseImage 호출 — 파일: {}, 크기: {}B",
                imageFile.getOriginalFilename(), imageFile.getSize());
        try {
            String mimeType = imageFile.getContentType() != null ? imageFile.getContentType() : "image/jpeg";
            String base64Image = Base64.getEncoder().encodeToString(imageFile.getBytes());

            String prompt = """
                    당신은 스마트폰 파손 진단 전문가입니다.
                    첨부된 이미지를 분석하여 파손 상태를 간결하고 명확하게 설명해주세요.
                    - 파손 부위와 상태를 구체적으로 서술 (예: 전면 디스플레이 좌측 하단부 파손, 액정 내부 번짐 확인됨)
                    - 전문 용어를 사용하여 2~3문장 이내로 작성
                    - 파손이 확인되지 않으면 "육안으로 확인되는 파손이 없습니다"라고 답변
                    - JSON 형식 없이 순수 텍스트로만 반환
                    """;

            Map<String, Object> requestBody = Map.of(
                    "contents", new Object[]{
                            Map.of("parts", new Object[]{
                                    Map.of("inlineData", Map.of(
                                            "mimeType", mimeType,
                                            "data", base64Image
                                    )),
                                    Map.of("text", prompt)
                            })
                    },
                    "generationConfig", Map.of("temperature", 0.1)
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String urlWithKey = apiUrl + "?key=" + apiKey;
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            int maxRetries = 3;
            for (int attempt = 1; attempt <= maxRetries; attempt++) {
                try {
                    log.info("[GeminiService] diagnoseImage API 호출 시도 ({}/{})", attempt, maxRetries);
                    ResponseEntity<String> response = restTemplate.postForEntity(urlWithKey, entity, String.class);
                    JsonNode root = objectMapper.readTree(response.getBody());
                    JsonNode parts = root.path("candidates").get(0).path("content").path("parts");
                    String responseText = "";
                    for (JsonNode part : parts) {
                        if (!part.path("thought").asBoolean(false)) {
                            responseText = part.path("text").asText();
                            break;
                        }
                    }
                    log.info("[GeminiService] diagnoseImage 성공 ({}/{}) — 응답 {}자", attempt, maxRetries, responseText.length());
                    return responseText;
                } catch (org.springframework.web.client.HttpServerErrorException e) {
                    if (e.getStatusCode().value() == 503 && attempt < maxRetries) {
                        long delay = 2000L * attempt;
                        log.warn("[GeminiService] diagnoseImage 503 응답 — {}초 후 재시도 ({}/{}) | body: {}",
                                delay / 1000, attempt, maxRetries, e.getResponseBodyAsString());
                        try { Thread.sleep(delay); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
                    } else {
                        log.error("[GeminiService] diagnoseImage API 오류 — status: {}, body: {}, 파일: {}",
                                e.getStatusCode(), e.getResponseBodyAsString(), imageFile.getOriginalFilename(), e);
                        throw new RuntimeException("이미지 분석 중 오류가 발생했습니다.", e);
                    }
                }
            }
            log.error("[GeminiService] diagnoseImage 최대 재시도 초과 — 파일: {}", imageFile.getOriginalFilename());
            throw new RuntimeException("AI 서비스가 일시적으로 불안정합니다. 잠시 후 다시 시도해주세요.");
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("[GeminiService] diagnoseImage 실패: {}", e.getMessage());
            throw new RuntimeException("이미지 분석 중 오류가 발생했습니다.", e);
        }
    }
}
