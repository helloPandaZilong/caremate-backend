package com.caremate.admin.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.insurance.dto.InsuranceProductRequest;
import com.caremate.insurance.entity.InsuranceProduct;
import com.caremate.insurance.repository.InsuranceProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminInsuranceProductService {

    private final InsuranceProductRepository repository;

    @Transactional
    public Long create(InsuranceProductRequest req) {
        return repository.save(req.toEntity()).getId();
    }

    @Transactional
    public void update(Long productId, InsuranceProductRequest req) {
        InsuranceProduct product = repository.findById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        product.update(req.toEntity());   // 더티체킹으로 UPDATE
    }

    @Transactional
    public void delete(Long productId) {
        if (!repository.existsById(productId)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        // ※ member_insurance_policies(2번 테이블)가 FK 참조 중이면 DB 제약으로 실패합니다.
        //    운영에서는 "참조 존재 시 삭제 차단" 또는 soft-delete 컬럼 도입을 권장(스키마 확장 합의).
        repository.deleteById(productId);
    }
}
