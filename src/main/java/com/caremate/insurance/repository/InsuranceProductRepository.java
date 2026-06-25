package com.caremate.insurance.repository;

import com.caremate.insurance.entity.InsuranceProduct;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * [가정/참고용] insurance 도메인(2번) 소유 리포지토리.
 * 2번 실제 코드를 받으면 교체. findById 는 JpaRepository 상속으로 제공.
 */
public interface InsuranceProductRepository extends JpaRepository<InsuranceProduct, Long> {
}