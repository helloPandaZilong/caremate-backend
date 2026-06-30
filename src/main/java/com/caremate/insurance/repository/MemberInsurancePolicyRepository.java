package com.caremate.insurance.repository;

import com.caremate.insurance.entity.MemberInsurancePolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemberInsurancePolicyRepository extends JpaRepository<MemberInsurancePolicy, Long> {

    List<MemberInsurancePolicy> findAllByMemberIdAndStatusNot(Long memberId, String excludedStatus);

    List<MemberInsurancePolicy> findAllByMemberIdAndStatus(Long memberId, String status);

    Optional<MemberInsurancePolicy> findByIdAndMemberId(Long id, Long memberId);

    boolean existsByMemberIdAndProviderTypeAndStatus(Long memberId, String providerType, String status);
}
