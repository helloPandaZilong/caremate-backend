package com.caremate.admin.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.insurance.dto.InsuranceProductRequest;
import com.caremate.insurance.dto.InsuranceProductResponse;
import com.caremate.insurance.entity.InsuranceProduct;
import com.caremate.insurance.repository.InsuranceProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminInsuranceProductService {

    private final InsuranceProductRepository repository;

    // ── 조회 ────────────────────────────────────────────────────────────────────

    /**
     * 전체 보험 상품 목록 조회.
     * 운영 상품 수가 많지 않으므로 페이징 없이 전체 반환합니다.
     * 정렬 기준: 생성일 최신순(DB 기본 PK 오름차순)
     */
    @Transactional(readOnly = true)
    public List<InsuranceProductResponse> list() {
        return repository.findAll().stream()
                .map(InsuranceProductResponse::from)
                .toList();
    }

    /**
     * 보험 상품 단건 조회.
     * 수정 모달 초기값 설정에 사용됩니다.
     */
    @Transactional(readOnly = true)
    public InsuranceProductResponse findOne(Long productId) {
        return repository.findById(productId)
                .map(InsuranceProductResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    // ── 변경 ────────────────────────────────────────────────────────────────────

    /**
     * 보험 상품 등록.
     * 생성된 상품 ID를 반환하여 프론트엔드에서 목록에 바로 추가할 수 있도록 합니다.
     */
    @Transactional
    public Long create(InsuranceProductRequest req) {
        return repository.save(req.toEntity()).getId();
    }

    /**
     * 보험 상품 수정.
     * 더티 체킹으로 변경사항을 자동 반영합니다.
     */
    @Transactional
    public void update(Long productId, InsuranceProductRequest req) {
        InsuranceProduct product = repository.findById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        product.update(req.toEntity());
    }

    /**
     * 보험 상품 삭제.
     * ※ member_insurance_policies 테이블이 FK 참조 중이면 DB 제약으로 실패합니다.
     *    운영에서는 "참조 존재 시 삭제 차단" 또는 soft-delete 컬럼 도입을 권장합니다.
     */
    @Transactional
    public void delete(Long productId) {
        if (!repository.existsById(productId)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        repository.deleteById(productId);
    }
}
