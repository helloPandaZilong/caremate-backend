package com.caremate.payment.client.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 토스페이먼츠 결제 취소 API 요청 본문.
 * POST https://api.tosspayments.com/v1/payments/{paymentKey}/cancel
 */
@Getter
@Builder
public class TossCancelRequest {

    private String cancelReason;
}
