package com.caremate.auth.service;

import com.caremate.auth.dto.AddressResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 카카오 Local 주소 검색 API 호출 서비스.
 * 서버사이드에서 호출하므로 API 키가 클라이언트에 노출되지 않는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AddressService {

    // 키워드 검색 API: 부분 입력도 유연하게 처리하며 도로명/지번 주소 모두 반환
    private static final String KAKAO_KEYWORD_URL =
            "https://dapi.kakao.com/v2/local/search/keyword.json";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${kakao.api.key}")
    private String kakaoApiKey;

    public List<AddressResult> search(String query) {
        try {
            // size=15: 중복 제거 후 최소 10개 확보를 위해 여유 있게 요청
            String body = restClient.get()
                    .uri(KAKAO_KEYWORD_URL + "?query={q}&size=15", query)
                    .header("Authorization", "KakaoAK " + kakaoApiKey)
                    .retrieve()
                    .body(String.class);

            return parseDocuments(body);
        } catch (Exception e) {
            log.warn("[AddressService] 카카오 주소 검색 실패: query={}, error={}", query, e.getMessage());
            return List.of();
        }
    }

    private List<AddressResult> parseDocuments(String body) throws Exception {
        JsonNode root = objectMapper.readTree(body);
        JsonNode documents = root.path("documents");

        List<AddressResult> results = new ArrayList<>();
        // 키워드 검색은 같은 주소의 여러 장소를 반환할 수 있어 도로명 기준 중복 제거
        Set<String> seen = new LinkedHashSet<>();

        for (JsonNode doc : documents) {
            // 키워드 검색 API: road_address_name, address_name이 최상위 필드
            String roadAddr  = doc.path("road_address_name").asText();
            String jibunAddr = doc.path("address_name").asText();

            // 주소 정보가 없는 항목 제외
            if (roadAddr.isBlank() && jibunAddr.isBlank()) continue;

            // 도로명주소 우선, 없으면 지번주소 기준으로 중복 제거
            String dedupeKey = roadAddr.isBlank() ? jibunAddr : roadAddr;
            if (!seen.add(dedupeKey)) continue;

            String lat = String.format("%.6f", doc.path("y").asDouble());
            String lng = String.format("%.6f", doc.path("x").asDouble());

            results.add(new AddressResult(
                    roadAddr.isBlank()  ? null : roadAddr,
                    jibunAddr.isBlank() ? null : jibunAddr,
                    lat,
                    lng
            ));
        }
        return results;
    }
}
