package com.caremate.insurance.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.insurance.dto.InsuranceProductResponse;
import com.caremate.insurance.entity.InsuranceProduct;
import com.caremate.insurance.repository.InsuranceProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InsuranceProductService {

    private final InsuranceProductRepository insuranceProductRepository;

    public List<InsuranceProductResponse> findAll(String providerType) {
        List<InsuranceProduct> products = (providerType == null || providerType.isBlank())
                ? insuranceProductRepository.findAll()
                : insuranceProductRepository.findAllByProviderType(providerType);
        return products.stream().map(InsuranceProductResponse::from).toList();
    }

    public InsuranceProductResponse findById(Long productId) {
        InsuranceProduct product = insuranceProductRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "보험 상품을 찾을 수 없습니다: " + productId));
        return InsuranceProductResponse.from(product);
    }

    public InsuranceProduct getOrThrow(Long productId) {
        return insuranceProductRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "보험 상품을 찾을 수 없습니다: " + productId));
    }
}
