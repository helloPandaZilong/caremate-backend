package com.caremate.auth.dto;

/**
 * 주소 검색 결과 DTO.
 *
 * 카카오 API 응답에서 필요한 필드만 추출해 프론트엔드로 전달한다.
 * - roadAddress : 도로명주소 (없으면 null)
 * - jibunAddress: 지번주소
 * - latitude    : 위도 (소수점 6자리)
 * - longitude   : 경도 (소수점 6자리)
 */
public record AddressResult(
        String roadAddress,
        String jibunAddress,
        String latitude,
        String longitude
) {}
