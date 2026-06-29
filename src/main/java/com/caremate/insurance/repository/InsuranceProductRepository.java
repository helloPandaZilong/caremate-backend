package com.caremate.insurance.repository;

import com.caremate.insurance.entity.InsuranceProduct;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InsuranceProductRepository extends JpaRepository<InsuranceProduct, Long> {
    List<InsuranceProduct> findAllByProviderType(String providerType);
}
