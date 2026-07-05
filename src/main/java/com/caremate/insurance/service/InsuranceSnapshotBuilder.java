package com.caremate.insurance.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.insurance.dto.InsuranceSnapshotItem;
import com.caremate.insurance.entity.InsuranceProduct;
import com.caremate.insurance.entity.MemberInsurancePolicy;
import com.caremate.insurance.repository.InsuranceProductRepository;
import com.caremate.insurance.repository.MemberInsurancePolicyRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InsuranceSnapshotBuilder {

    private final MemberInsurancePolicyRepository policyRepository;
    private final InsuranceProductRepository productRepository;
    private final ObjectMapper objectMapper;

    /**
     * 회원이 선택한 ACTIVE 정책 ID 목록 -> 스냅샷 JSON 문자열.
     * - claimOrder: TELECOM=1, CARD=2 (협업 합의 9.3)
     * - 선택된 policy 중 본인 소유/ACTIVE 가 아닌 것 있으면 예외.
     */
    public String buildSnapshotJson(Long memberId, Collection<Long> policyIds) {
        if (policyIds == null || policyIds.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "보험 정책을 1건 이상 선택해야 합니다.");
        }

        List<MemberInsurancePolicy> policies = policyRepository.findAllById(policyIds);
        if (policies.size() != policyIds.size()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                    "일부 보험 정책을 찾을 수 없습니다.");
        }
        for (MemberInsurancePolicy p : policies) {
            if (!p.getMemberId().equals(memberId)) {
                throw new BusinessException(ErrorCode.FORBIDDEN,
                        "본인의 보험 정책이 아닙니다: " + p.getId());
            }
            if (!p.isActive()) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                        "ACTIVE 상태가 아닌 보험 정책입니다: " + p.getId());
            }
        }

        // 상품 정보 일괄 조회
        List<Long> productIds = policies.stream()
                .map(MemberInsurancePolicy::getInsuranceProductId).toList();
        Map<Long, InsuranceProduct> productMap = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(InsuranceProduct::getId, p -> p));

        List<InsuranceSnapshotItem> items = new ArrayList<>();
        for (MemberInsurancePolicy policy : policies) {
            InsuranceProduct product = productMap.get(policy.getInsuranceProductId());
            if (product == null) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "보험 상품을 찾을 수 없습니다: " + policy.getInsuranceProductId());
            }
            int claimOrder = "TELECOM".equals(policy.getProviderType()) ? 1 : 2;
            items.add(InsuranceSnapshotItem.builder()
                    .policyId(policy.getId())
                    .providerType(policy.getProviderType())
                    .providerName(product.getProviderName())
                    .claimOrder(claimOrder)
                    .coveragePerIncident(product.getCoveragePerIncident())
                    .annualLimit(product.getAnnualLimit())
                    .annualClaimLimit(product.getAnnualClaimLimit())
                    .selfPayType(product.getSelfPayType())
                    .selfPayRate(product.getSelfPayRate())
                    .selfPayAmount(product.getSelfPayAmount())
                    .minSelfPayAmount(product.getMinSelfPayAmount())
                    .claimChannelType(product.getClaimChannelType())
                    .claimChannelValue(product.getClaimChannelValue())
                    .build());
        }
        // claimOrder 오름차순(TELECOM 우선)
        items.sort((a, b) -> Integer.compare(a.getClaimOrder(), b.getClaimOrder()));

        try {
            return objectMapper.writeValueAsString(items);
        } catch (JacksonException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "보험 스냅샷 직렬화에 실패했습니다.");
        }
    }

    /**
     * 스냅샷 JSON에서 policyId 목록 추출 (보험 삭제 검증 등에 사용).
     */
    public List<Long> extractPolicyIds(String snapshotJson) {
        if (snapshotJson == null || snapshotJson.isBlank()) return List.of();
        try {
            List<InsuranceSnapshotItem> items = objectMapper.readValue(
                    snapshotJson, new TypeReference<>() {});
            return items.stream().map(InsuranceSnapshotItem::getPolicyId).toList();
        } catch (JacksonException e) {
            return List.of();
        }
    }
}
