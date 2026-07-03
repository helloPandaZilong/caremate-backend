package com.caremate.shop.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.shop.dto.ShopReviewCreateRequest;
import com.caremate.shop.dto.ShopReviewResponse;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.entity.ShopReview;
import com.caremate.shop.repository.RepairShopRepository;
import com.caremate.shop.repository.ShopReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShopReviewService {

    /** 결제 완료 이후 상태에서만 별점 작성을 허용한다. */
    private static final Set<OrderStatus> REVIEWABLE_STATUSES = EnumSet.of(
            OrderStatus.PAYMENT_COMPLETED,
            OrderStatus.CLAIM_REQUESTED,
            OrderStatus.CLAIM_COMPLETED,
            OrderStatus.RECEIPT_UPLOADED
    );

    private final ShopReviewRepository shopReviewRepository;
    private final RepairOrderRepository repairOrderRepository;
    private final RepairShopRepository repairShopRepository;

    @Transactional
    public ShopReviewResponse create(Long memberId, ShopReviewCreateRequest request) {
        RepairOrder order = repairOrderRepository.findByIdAndMemberId(request.getRepairOrderId(), memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "본인 명의의 접수 건을 찾을 수 없습니다: " + request.getRepairOrderId()));

        if (!REVIEWABLE_STATUSES.contains(order.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "결제 완료 이후에만 별점을 남길 수 있습니다. 현재 상태: " + order.getStatus());
        }

        if (shopReviewRepository.existsByRepairOrderId(order.getId())) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE,
                    "이미 별점을 남긴 접수 건입니다: " + order.getId());
        }

        ShopReview review = ShopReview.builder()
                .repairOrderId(order.getId())
                .memberId(memberId)
                .repairShopId(order.getRepairShopId())
                .rating(request.getRating())
                .build();
        shopReviewRepository.save(review);

        applyRatingToShop(order.getRepairShopId(), request.getRating());

        return ShopReviewResponse.from(review);
    }

    public Page<ShopReviewResponse> findByShop(Long shopId, int page, int size) {
        return shopReviewRepository.findAllByRepairShopIdOrderByCreatedAtDesc(shopId, PageRequest.of(page, size))
                .map(ShopReviewResponse::from);
    }

    /** 본인 명의 접수 건에 남긴 별점을 조회한다. 아직 남기지 않았다면 null을 반환한다. */
    public ShopReviewResponse findByOrder(Long memberId, Long repairOrderId) {
        repairOrderRepository.findByIdAndMemberId(repairOrderId, memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "본인 명의의 접수 건을 찾을 수 없습니다: " + repairOrderId));

        return shopReviewRepository.findByRepairOrderId(repairOrderId)
                .map(ShopReviewResponse::from)
                .orElse(null);
    }

    private void applyRatingToShop(Long shopId, int newRating) {
        RepairShop shop = repairShopRepository.findById(shopId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "수리점을 찾을 수 없습니다: " + shopId));

        int prevCount = shop.getReviewCount() == null ? 0 : shop.getReviewCount();
        BigDecimal prevAvg = shop.getAvgRating() == null ? BigDecimal.ZERO : shop.getAvgRating();

        int newCount = prevCount + 1;
        BigDecimal newAvg = prevAvg.multiply(BigDecimal.valueOf(prevCount))
                .add(BigDecimal.valueOf(newRating))
                .divide(BigDecimal.valueOf(newCount), 2, RoundingMode.HALF_UP);

        shop.setReviewCount(newCount);
        shop.setAvgRating(newAvg);
    }
}
