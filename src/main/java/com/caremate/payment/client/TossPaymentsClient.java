package com.caremate.payment.client;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.payment.client.dto.TossCancelRequest;
import com.caremate.payment.client.dto.TossConfirmRequest;
import com.caremate.payment.client.dto.TossErrorResponse;
import com.caremate.payment.client.dto.TossPaymentResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 토스페이먼츠 결제 승인/취소 API 연동 클라이언트.
 *
 * 흐름(18.9 PG 결제 신뢰 검증 규약):
 *  - ready: 서버가 orderNo(=토스 orderId)·금액을 생성 → FE가 토스 SDK(requestPayment)로 결제창 호출
 *  - confirm: FE가 successUrl 리다이렉트로 받은 paymentKey·orderId·amount를 서버에 전달
 *             → 서버가 본 클라이언트로 토스 결제 승인 API를 호출해 승인 상태·금액을 재검증
 *  - cancel: 환불 시 저장해둔 paymentKey로 토스 결제 취소 API 호출
 *
 * 인증: 토스페이먼츠는 시크릿 키를 Basic 인증의 사용자 ID로 사용하고 비밀번호는 비워둔다
 * (시크릿키 + ":" 를 Base64 인코딩).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TossPaymentsClient {

    @Value("${toss.payments.secret-key}")
    private String secretKey;

    @Value("${toss.payments.base-url}")
    private String baseUrl;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    /**
     * 결제 승인 API 호출.
     * POST {baseUrl}/v1/payments/confirm  body: {paymentKey, orderId, amount}
     *
     * @param paymentKey 토스 발급 결제 키 (FE가 successUrl 쿼리파라미터로 전달받은 값)
     * @param orderId    우리 시스템의 repair_orders.order_no (결제 준비 시 토스에 보낸 값과 동일해야 함)
     * @param amount     검증할 결제 금액
     */
    public TossPaymentResponse confirm(String paymentKey, String orderId, int amount) {
        TossConfirmRequest body = TossConfirmRequest.builder()
                .paymentKey(paymentKey)
                .orderId(orderId)
                .amount(amount)
                .build();
        return call("/v1/payments/confirm", body, ErrorCode.PG_CONFIRM_FAILED);
    }

    /**
     * 결제 취소(환불) API 호출.
     * POST {baseUrl}/v1/payments/{paymentKey}/cancel  body: {cancelReason}
     */
    public TossPaymentResponse cancel(String paymentKey, String cancelReason) {
        TossCancelRequest body = TossCancelRequest.builder()
                .cancelReason(cancelReason)
                .build();
        return call("/v1/payments/" + paymentKey + "/cancel", body, ErrorCode.PG_CANCEL_FAILED);
    }

    // ── 내부 공통 호출 로직 ──────────────────────────────────────────────────

    private TossPaymentResponse call(String path, Object requestBody, ErrorCode failureCode) {
        try {
            // 메시지 컨버터 설정 차이에 무관하게 동작하도록 String으로 받아 직접 파싱
            // (GoogleOAuth2Service와 동일한 패턴)
            String json = restClient.post()
                    .uri(baseUrl + path)
                    .header(HttpHeaders.AUTHORIZATION, basicAuthHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            return objectMapper.readValue(json, TossPaymentResponse.class);

        } catch (RestClientResponseException e) {
            // 토스 4xx/5xx 응답 — { "code": "...", "message": "..." } 형태
            String responseBody = e.getResponseBodyAsString();
            log.error("[토스페이먼츠] API 실패 status={}, body={}", e.getStatusCode(), responseBody);
            throw new BusinessException(failureCode, parseErrorMessage(responseBody));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("[토스페이먼츠] 응답 처리 오류: {}", e.getMessage());
            throw new BusinessException(failureCode, "토스페이먼츠 응답 처리 중 오류가 발생했습니다.");
        }
    }

    private String parseErrorMessage(String responseBody) {
        try {
            TossErrorResponse error = objectMapper.readValue(responseBody, TossErrorResponse.class);
            return "[%s] %s".formatted(error.code(), error.message());
        } catch (Exception ex) {
            return "토스페이먼츠 API 오류가 발생했습니다.";
        }
    }

    private String basicAuthHeader() {
        String encoded = Base64.getEncoder()
                .encodeToString((secretKey + ":").getBytes(StandardCharsets.UTF_8));
        return "Basic " + encoded;
    }
}
