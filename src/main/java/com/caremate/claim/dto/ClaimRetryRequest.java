package com.caremate.claim.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * POST /api/admin/claims/packages/retry 요청 DTO.
 *
 * orderIds 를 비워서 보내면 실패 건 전체를 재시도한다.
 * 특정 건만 재시도하려면 orderId 목록을 지정한다.
 */
@Getter
@NoArgsConstructor
public class ClaimRetryRequest {

    /**
     * 재시도할 주문 ID 목록.
     * 비어있으면 CLAIM_REQUESTED 상태의 실패 건 전체를 재시도.
     */
    private List<Long> orderIds;

    public boolean isRetryAll() {
        return orderIds == null || orderIds.isEmpty();
    }
}
