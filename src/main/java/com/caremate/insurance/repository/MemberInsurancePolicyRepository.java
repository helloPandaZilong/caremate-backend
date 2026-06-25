package com.caremate.insurance.repository;

import com.caremate.insurance.entity.MemberInsurancePolicy;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * [가정/참고용] insurance 도메인(2번) 소유 리포지토리.
 * 2번 구현시 교체예정
 */
public interface MemberInsurancePolicyRepository extends JpaRepository<MemberInsurancePolicy, Long> {
}