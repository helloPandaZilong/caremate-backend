package com.caremate.order.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.security.AuthUtil;
import com.caremate.global.service.S3UploadService;
import com.caremate.notification.event.RepairImpossibleEvent;
import com.caremate.order.dto.*;
import com.caremate.order.entity.OrderImage;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.OrderStatusHistory;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.event.OrderStatusChangedEvent;
import com.caremate.order.repository.OrderImageRepository;
import com.caremate.order.repository.OrderStatusHistoryRepository;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.member.repository.MemberRepository;
import com.caremate.shop.repository.RepairShopRepository; // cross-domain: 자점 ID 조회용 (shop 패키지 소유)
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShopOrderService {

    private final RepairOrderRepository repairOrderRepository;
    private final OrderImageRepository orderImageRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final RepairShopRepository repairShopRepository;
    private final MemberRepository memberRepository;
    private final AuthUtil authUtil;
    private final ApplicationEventPublisher eventPublisher;
    private final S3UploadService s3UploadService;

    // ------------------------------------------------------------------
    // 조회 (2주차)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<OrderListItemResponse> getOrders(List<OrderStatus> statuses, LocalDate dateFrom, LocalDate dateTo,
                                                  String customerName, Pageable pageable) {
        Long shopId = currentShopId();
        String nameFilter = (customerName != null && !customerName.isBlank()) ? customerName.trim() : null;
        List<OrderStatus> statusFilter = (statuses == null || statuses.isEmpty()) ? null : statuses;
        return repairOrderRepository.searchByShop(shopId, statusFilter, dateFrom, dateTo, nameFilter, pageable)
                .map(this::toListItem);
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getOrderDetail(Long orderId) {
        Long shopId = currentShopId();
        RepairOrder order = findOwnedOrder(orderId, shopId);

        List<OrderImage> images = orderImageRepository.findByRepairOrderId(orderId);
        List<String> customerUrls = filterCustomerImages(images, OrderImage.ImageType.BEFORE_REPAIR);
        List<String> beforeUrls = filterImages(images, OrderImage.ImageType.BEFORE_REPAIR);
        List<String> afterUrls = filterImages(images, OrderImage.ImageType.AFTER_REPAIR);

        return new OrderDetailResponse(
                order.getId(),
                order.getOrderNo(),
                order.getMemberId(),
                resolveCustomerName(order.getMemberId()),
                order.getDamageDescription(),
                order.getReservedVisitAt(),
                order.getStatus(),
                order.getRejectedReason(),
                customerUrls,
                beforeUrls,
                afterUrls,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryItemResponse> getStatusHistories(Long orderId) {
        Long shopId = currentShopId();
        findOwnedOrder(orderId, shopId); // 자점 데이터 접근 권한 확인

        return statusHistoryRepository.findByRepairOrderIdOrderByChangedAtAsc(orderId).stream()
                .map(h -> new StatusHistoryItemResponse(
                        h.getPreviousStatus(), h.getChangedStatus(), h.getChangedBy(), h.getNote(), h.getChangedAt()
                ))
                .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------
    // 상태 전이 (3주차)
    // ------------------------------------------------------------------

    @Transactional
    public OrderStatusChangeResponse accept(Long orderId) {
        return transitionStatus(orderId, OrderStatus.RECEIVED, OrderStatus.ACCEPTED, null);
    }

    @Transactional
    public OrderStatusChangeResponse reject(Long orderId, RejectOrderRequest request) {
        Long shopId = currentShopId();
        RepairOrder order = lockOwnedOrderForUpdate(orderId, shopId);

        guardStatus(order, OrderStatus.RECEIVED, OrderStatus.REJECTED);

        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.REJECTED);
        order.setRejectedReason(request.reason());
        repairOrderRepository.save(order);

        recordHistoryAndPublish(order, previous, OrderStatus.REJECTED, request.reason());

        return new OrderStatusChangeResponse(orderId, previous, OrderStatus.REJECTED);
    }

    @Transactional
    public OrderStatusChangeResponse startRepair(Long orderId) {
        return transitionStatus(orderId, OrderStatus.ACCEPTED, OrderStatus.IN_REPAIR, null);
    }

    /** PATCH /api/shop/orders/{orderId}/no-show - NoShowScheduler의 수동 보조 수단 */
    @Transactional
    public OrderStatusChangeResponse manualNoShow(Long orderId) {
        return transitionStatus(orderId, OrderStatus.ACCEPTED, OrderStatus.NO_SHOW, "수리점 수동 노쇼 처리");
    }

    @Transactional
    public OrderStatusChangeResponse completeRepair(Long orderId) {
        Long shopId = currentShopId();
        RepairOrder order = lockOwnedOrderForUpdate(orderId, shopId);
        // saveReport가 이미 전이한 경우 중복 호출 방어 (idempotent)
        if (order.getStatus() == OrderStatus.REPAIR_DONE) {
            return new OrderStatusChangeResponse(orderId, OrderStatus.REPAIR_DONE, OrderStatus.REPAIR_DONE);
        }
        guardStatus(order, OrderStatus.IN_REPAIR, OrderStatus.REPAIR_DONE);
        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.REPAIR_DONE);
        repairOrderRepository.save(order);
        recordHistoryAndPublish(order, previous, OrderStatus.REPAIR_DONE, null);
        return new OrderStatusChangeResponse(orderId, previous, OrderStatus.REPAIR_DONE);
    }

    @Transactional
    public OrderStatusChangeResponse repairImpossible(Long orderId, RejectOrderRequest request) {
        Long shopId = currentShopId();
        RepairOrder order = lockOwnedOrderForUpdate(orderId, shopId);

        guardStatus(order, OrderStatus.IN_REPAIR, OrderStatus.REPAIR_IMPOSSIBLE);

        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.REPAIR_IMPOSSIBLE);
        order.setRejectedReason(request.reason());
        repairOrderRepository.save(order);

        recordHistoryAndPublish(order, previous, OrderStatus.REPAIR_IMPOSSIBLE, request.reason());

        // 고객 알림 직접 발행 — 결제 요청 없이 수리 불가 메시지만 전달
        String orderNo = order.getOrderNo();
        eventPublisher.publishEvent(new RepairImpossibleEvent(
                order.getMemberId(), orderId, orderNo, request.reason()));

        return new OrderStatusChangeResponse(orderId, previous, OrderStatus.REPAIR_IMPOSSIBLE);
    }

    // ------------------------------------------------------------------
    // 내부 공통 로직
    // ------------------------------------------------------------------

    /**
     * 공통 상태 전이 처리 (수락 / 수리시작 / 수동 노쇼 공용).
     * 1) 자점 데이터인지 + 비관적 락(SELECT ... FOR UPDATE)으로 조회
     * 2) 현재 상태가 fromStatus와 일치하는지 가드 → 불일치 시 409 INVALID_STATE_TRANSITION
     * 3) status 변경 저장
     * 4) order_status_histories INSERT (삭제/수정 금지)
     * 5) 알림 발송용 이벤트 발행 (3번이 AFTER_COMMIT으로 구독)
     */
    private OrderStatusChangeResponse transitionStatus(Long orderId, OrderStatus fromStatus,
                                                         OrderStatus toStatus, String note) {
        Long shopId = currentShopId();
        RepairOrder order = lockOwnedOrderForUpdate(orderId, shopId);

        guardStatus(order, fromStatus, toStatus);

        OrderStatus previous = order.getStatus();
        order.setStatus(toStatus);
        repairOrderRepository.save(order);

        recordHistoryAndPublish(order, previous, toStatus, note);

        return new OrderStatusChangeResponse(orderId, previous, toStatus);
    }

    private void guardStatus(RepairOrder order, OrderStatus expected, OrderStatus target) {
        if (order.getStatus() != expected) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    String.format("현재 상태(%s)에서 %s로 전이할 수 없습니다.", order.getStatus(), target));
        }
    }

    private void recordHistoryAndPublish(RepairOrder order, OrderStatus previous, OrderStatus changed, String note) {
        Long changedBy = authUtil.getCurrentMemberId();

        statusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(order.getId())
                .previousStatus(previous)
                .changedStatus(changed)
                .changedBy(changedBy)
                .note(note)
                .build());

        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                this, order.getId(), order.getMemberId(), previous, changed, note));
    }

    private RepairOrder lockOwnedOrderForUpdate(Long orderId, Long shopId) {
        try {
            return repairOrderRepository.findByIdAndRepairShopIdForUpdate(orderId, shopId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "접수 건을 찾을 수 없습니다."));
        } catch (PessimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "다른 요청에 의해 이미 상태가 변경되었습니다. 새로고침 후 다시 시도해주세요.");
        }
    }

    private RepairOrder findOwnedOrder(Long orderId, Long shopId) {
        return repairOrderRepository.findByIdAndRepairShopId(orderId, shopId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "접수 건을 찾을 수 없습니다."));
    }

    private Long currentShopId() {
        Long memberId = authUtil.getCurrentMemberId();
        return repairShopRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "수리점 정보를 찾을 수 없습니다."))
                .getId();
    }

    private List<String> filterImages(List<OrderImage> images, OrderImage.ImageType type) {
        return images.stream()
                .filter(i -> i.getImageType() == type)
                .filter(i -> i.getImageKey().startsWith("order-images/")) // 수리점 직접 업로드만
                .map(i -> s3UploadService.generatePresignedUrl(i.getImageKey()))
                .collect(Collectors.toList());
    }

    private List<String> filterCustomerImages(List<OrderImage> images, OrderImage.ImageType type) {
        return images.stream()
                .filter(i -> i.getImageType() == type)
                .filter(i -> i.getImageKey().startsWith("orders/")) // 고객 접수 시 업로드만
                .map(i -> s3UploadService.generatePresignedUrl(i.getImageKey()))
                .collect(Collectors.toList());
    }

    private OrderListItemResponse toListItem(RepairOrder o) {
        return new OrderListItemResponse(
                o.getId(), o.getOrderNo(), resolveCustomerName(o.getMemberId()),
                o.getStatus(), o.getReservedVisitAt(), o.getCreatedAt(),
                o.getDamageDescription()
        );
    }

    private String resolveCustomerName(Long memberId) {
        return memberRepository.findById(memberId)
                .map(m -> m.getName())
                .orElse("고객#" + memberId);
    }
}
