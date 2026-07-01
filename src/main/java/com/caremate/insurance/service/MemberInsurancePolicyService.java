package com.caremate.insurance.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.insurance.dto.PolicyCreateRequest;
import com.caremate.insurance.dto.PolicyResponse;
import com.caremate.insurance.dto.PolicyUpdateRequest;
import com.caremate.insurance.entity.InsuranceProduct;
import com.caremate.insurance.entity.MemberInsurancePolicy;
import com.caremate.insurance.repository.InsuranceProductRepository;
import com.caremate.insurance.repository.MemberInsurancePolicyRepository;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberInsurancePolicyService {

    private final MemberInsurancePolicyRepository policyRepository;
    private final InsuranceProductRepository productRepository;
    private final RepairOrderRepository repairOrderRepository;
    private final InsuranceSnapshotBuilder snapshotBuilder;

    public List<PolicyResponse> findAll(Long memberId) {
        List<MemberInsurancePolicy> policies = policyRepository
                .findAllByMemberIdAndStatusNot(memberId, MemberInsurancePolicy.STATUS_DELETED);
        if (policies.isEmpty()) return List.of();

        Map<Long, InsuranceProduct> productMap = productRepository
                .findAllById(policies.stream().map(MemberInsurancePolicy::getInsuranceProductId).toList())
                .stream().collect(Collectors.toMap(InsuranceProduct::getId, p -> p));

        return policies.stream()
                .map(p -> PolicyResponse.from(p, productMap.get(p.getInsuranceProductId())))
                .toList();
    }

    public PolicyResponse findOne(Long memberId, Long policyId) {
        MemberInsurancePolicy policy = getOwnedOrThrow(memberId, policyId);
        InsuranceProduct product = productRepository.findById(policy.getInsuranceProductId()).orElse(null);
        return PolicyResponse.from(policy, product);
    }

    @Transactional
    public PolicyResponse create(Long memberId, PolicyCreateRequest req) {
        if (req.getEndDate().isBefore(req.getStartDate())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "종료일은 시작일 이후여야 합니다.");
        }
        InsuranceProduct product = productRepository.findById(req.getInsuranceProductId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "보험 상품을 찾을 수 없습니다: " + req.getInsuranceProductId()));

        // 동일 provider_type ACTIVE 중복 금지
        boolean dup = policyRepository.existsByMemberIdAndProviderTypeAndStatus(
                memberId, product.getProviderType(), MemberInsurancePolicy.STATUS_ACTIVE);
        if (dup) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE,
                    "이미 ACTIVE 상태의 동일 유형 보험이 있습니다: " + product.getProviderType());
        }

        // 가입 전 기사용 청구 횟수/금액은 상품의 연간 한도를 초과할 수 없음
        int priorClaimCount = req.getPriorClaimCount() != null ? req.getPriorClaimCount() : 0;
        int priorClaimedAmount = req.getPriorClaimedAmount() != null ? req.getPriorClaimedAmount() : 0;
        if (priorClaimCount > product.getAnnualClaimLimit()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "기사용 청구 횟수가 상품의 연간 한도를 초과했습니다. 입력=" + priorClaimCount
                            + ", 한도=" + product.getAnnualClaimLimit());
        }
        if (priorClaimedAmount > product.getAnnualLimit()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "기사용 청구 금액이 상품의 연간 한도를 초과했습니다. 입력=" + priorClaimedAmount
                            + ", 한도=" + product.getAnnualLimit());
        }

        MemberInsurancePolicy policy = MemberInsurancePolicy.builder()
                .memberId(memberId)
                .insuranceProductId(product.getId())
                .providerType(product.getProviderType())
                .policyNumber(req.getPolicyNumber())
                .startDate(req.getStartDate())
                .endDate(req.getEndDate())
                .initialClaimCount(priorClaimCount)
                .initialClaimedAmount(priorClaimedAmount)
                .build();
        policy = policyRepository.save(policy);
        return PolicyResponse.from(policy, product);
    }

    @Transactional
    public PolicyResponse update(Long memberId, Long policyId, PolicyUpdateRequest req) {
        if (req.getEndDate().isBefore(req.getStartDate())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "종료일은 시작일 이후여야 합니다.");
        }
        MemberInsurancePolicy policy = getOwnedOrThrow(memberId, policyId);
        if (!policy.isActive()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "ACTIVE 상태의 보험만 수정할 수 있습니다.");
        }
        policy.updateDetails(req.getPolicyNumber(), req.getStartDate(), req.getEndDate());
        InsuranceProduct product = productRepository.findById(policy.getInsuranceProductId()).orElse(null);
        return PolicyResponse.from(policy, product);
    }

    @Transactional
    public void delete(Long memberId, Long policyId) {
        MemberInsurancePolicy policy = getOwnedOrThrow(memberId, policyId);
        if (!policy.isActive()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "ACTIVE 상태가 아닌 보험은 삭제할 수 없습니다.");
        }
        // 진행 중 A/S 건의 insurance_snapshot에 이 policyId가 포함되면 삭제 불가
        List<RepairOrder> inProgress = repairOrderRepository
                .findInProgressByMember(memberId, OrderStatus.IN_PROGRESS);
        for (RepairOrder order : inProgress) {
            if (snapshotBuilder.extractPolicyIds(order.getInsuranceSnapshot()).contains(policyId)) {
                throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                        "진행 중 A/S 건에 사용 중인 보험은 삭제할 수 없습니다: " + order.getOrderNo());
            }
        }
        policy.markDeleted();
    }

    public MemberInsurancePolicy getOwnedOrThrow(Long memberId, Long policyId) {
        return policyRepository.findByIdAndMemberId(policyId, memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "보험 정책을 찾을 수 없습니다: " + policyId));
    }
}
