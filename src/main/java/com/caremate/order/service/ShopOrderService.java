package com.caremate.order.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.security.AuthUtil;
import com.caremate.order.dto.*;
import com.caremate.order.entity.OrderImage;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.OrderStatusHistory;
import com.caremate.order.entity.RepairOrder;
import com.caremate.notification.event.NoShowEvent;
import com.caremate.notification.event.OrderAcceptedEvent;
import com.caremate.notification.event.OrderRejectedEvent;
import com.caremate.order.repository.OrderImageRepository;
import com.caremate.order.repository.OrderStatusHistoryRepository;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.shop.entity.RepairShop;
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
    private final AuthUtil authUtil;
    private final ApplicationEventPublisher eventPublisher;

    // ------------------------------------------------------------------
    // 조회 (2주차)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<OrderListItemResponse> getOrders(OrderStatus status, LocalDate date, Pageable pageable) {
        Long shopId = currentShopId();
        return repairOrderRepository.searchByShop(shopId, status, date, pageable)
                .map(this::toListItem);
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getOrderDetail(Long orderId) {
        Long shopId = currentShopId();
        RepairOrder order = findOwnedOrder(orderId, shopId);

        List<OrderImage> images = orderImageRepository.findByRepairOrderId(orderId);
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
        RepairShop shop = currentShop();
        RepairOrder order = lockOwnedOrderForUpdate(orderId, shop.getId());

        guardStatus(order, OrderStatus.RECEIVED, OrderStatus.ACCEPTED);

        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.ACCEPTED);
        repairOrderRepository.save(order);

        recordHistory(order, previous, OrderStatus.ACCEPTED, null);
        eventPublisher.publishEvent(new OrderAcceptedEvent(
                order.getMemberId(), order.getId(), order.getOrderNo(),
                shop.getShopName(), shop.getAddress(), order.getReservedVisitAt()));

        return new OrderStatusChangeResponse(orderId, previous, OrderStatus.ACCEPTED);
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

        recordHistory(order, previous, OrderStatus.REJECTED, request.reason());
        eventPublisher.publishEvent(new OrderRejectedEvent(
                order.getMemberId(), order.getId(), order.getOrderNo(), request.reason()));

        return new OrderStatusChangeResponse(orderId, previous, OrderStatus.REJECTED);
    }

    @Transactional
    public OrderStatusChangeResponse startRepair(Long orderId) {
        // IN_REPAIR 전이는 알림 타입(10종)에 없는 구간이라 이벤트 발행 없음
        return transitionStatusWithoutNotification(orderId, OrderStatus.ACCEPTED, OrderStatus.IN_REPAIR, null);
    }

    /** PATCH /api/shop/orders/{orderId}/no-show - NoShowScheduler의 수동 보조 수단 */
    @Transactional
    public OrderStatusChangeResponse manualNoShow(Long orderId) {
        String note = "수리점 수동 노쇼 처리";
        RepairShop shop = currentShop();
        RepairOrder order = lockOwnedOrderForUpdate(orderId, shop.getId());

        guardStatus(order, OrderStatus.ACCEPTED, OrderStatus.NO_SHOW);

        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.NO_SHOW);
        repairOrderRepository.save(order);

        recordHistory(order, previous, OrderStatus.NO_SHOW, note);
        publishNoShowEvents(order, shop);

        return new OrderStatusChangeResponse(orderId, previous, OrderStatus.NO_SHOW);
    }

    /**
     * NO_SHOW는 명세서 기준 수신 대상이 "고객·수리점" 양쪽이라, NotificationEvent 컨벤션대로
     * 같은 데이터로 record를 두 번 publish 한다(고객 1회, 수리점 계정 1회).
     * NoShowScheduler(시스템 처리)에서도 동일하게 호출한다.
     */
    private void publishNoShowEvents(RepairOrder order, RepairShop shop) {
        eventPublisher.publishEvent(new NoShowEvent(
                order.getMemberId(), order.getId(), order.getOrderNo(),
                shop.getShopName(), order.getReservedVisitAt()));
        eventPublisher.publishEvent(new NoShowEvent(
                shop.getMemberId(), order.getId(), order.getOrderNo(),
                shop.getShopName(), order.getReservedVisitAt()));
    }

    // ------------------------------------------------------------------
    // 내부 공통 로직
    // ------------------------------------------------------------------

    /**
     * 알림 타입이 없는 전이 전용 공통 처리 (현재는 IN_REPAIR 전이만 해당).
     * 1) 자점 데이터인지 + 비관적 락(SELECT ... FOR UPDATE)으로 조회
     * 2) 현재 상태가 fromStatus와 일치하는지 가드 → 불일치 시 409 INVALID_STATE_TRANSITION
     * 3) status 변경 저장
     * 4) order_status_histories INSERT (삭제/수정 금지)
     * 알림 타입(ACCEPTED/REJECTED/NO_SHOW)이 있는 전이는 각 public 메서드에서
     * 3번이 정의한 전용 이벤트(OrderAcceptedEvent 등)를 직접 발행한다.
     */
    private OrderStatusChangeResponse transitionStatusWithoutNotification(Long orderId, OrderStatus fromStatus,
                                                         OrderStatus toStatus, String note) {
        Long shopId = currentShopId();
        RepairOrder order = lockOwnedOrderForUpdate(orderId, shopId);

        guardStatus(order, fromStatus, toStatus);

        OrderStatus previous = order.getStatus();
        order.setStatus(toStatus);
        repairOrderRepository.save(order);

        recordHistory(order, previous, toStatus, note);

        return new OrderStatusChangeResponse(orderId, previous, toStatus);
    }

    private void guardStatus(RepairOrder order, OrderStatus expected, OrderStatus target) {
        if (order.getStatus() != expected) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    String.format("현재 상태(%s)에서 %s로 전이할 수 없습니다.", order.getStatus(), target));
        }
    }

    private void recordHistory(RepairOrder order, OrderStatus previous, OrderStatus changed, String note) {
        Long changedBy = authUtil.getCurrentMemberId();

        statusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(order.getId())
                .previousStatus(previous)
                .changedStatus(changed)
                .changedBy(changedBy)
                .note(note)
                .build());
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
        return currentShop().getId();
    }

    /** 알림 이벤트에 shopName/address/memberId가 필요한 전이(수락/노쇼)에서 사용 */
    private RepairShop currentShop() {
        Long memberId = authUtil.getCurrentMemberId();
        return repairShopRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "수리점 정보를 찾을 수 없습니다."));
    }

    private List<String> filterImages(List<OrderImage> images, OrderImage.ImageType type) {
        return images.stream()
                .filter(i -> i.getImageType() == type)
                .map(OrderImage::getImageUrl)
                .collect(Collectors.toList());
    }

    private OrderListItemResponse toListItem(RepairOrder o) {
        return new OrderListItemResponse(
                o.getId(), o.getOrderNo(), resolveCustomerName(o.getMemberId()),
                o.getStatus(), o.getReservedVisitAt(), o.getCreatedAt()
        );
    }

    /**
     * ⚠️ 통합 주의: 고객 이름은 members 테이블(1번 소유)에 있다.
     * 현재는 JPA cross-domain join 없이 임시 placeholder를 반환한다.
     * 실제로는 MyBatis 조인(대시보드처럼) 또는 1번이 제공하는 MemberQueryService를
     * 호출하는 방식으로 1주차에 합의 후 교체해야 한다.
     */
    private String resolveCustomerName(Long memberId) {
        return "고객#" + memberId;
    }
}
