package com.caremate.order.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.security.AuthUtil;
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
import com.caremate.shop.repository.RepairShopRepository;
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

    @Transactional(readOnly = true)
    public Page<OrderListItemResponse> getOrders(String status, LocalDate date, Pageable pageable) {
        Long shopId = currentShopId();
        return repairOrderRepository.searchByShop(shopId, status, date, pageable)
                .map(this::toListItem);
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getOrderDetail(Long orderId) {
        Long shopId = currentShopId();
        RepairOrder order = findOwnedOrder(orderId, shopId);

        List<OrderImage> images = orderImageRepository.findAllByRepairOrderId(orderId);
        List<String> beforeUrls = filterImages(images, OrderImage.TYPE_BEFORE_REPAIR);
        List<String> afterUrls = filterImages(images, OrderImage.TYPE_AFTER_REPAIR);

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
        findOwnedOrder(orderId, shopId);

        return statusHistoryRepository.findAllByRepairOrderIdOrderByChangedAtAsc(orderId).stream()
                .map(h -> new StatusHistoryItemResponse(
                        h.getPreviousStatus(), h.getChangedStatus(), h.getChangedBy(), h.getNote(), h.getChangedAt()
                ))
                .collect(Collectors.toList());
    }

    @Transactional
    public OrderStatusChangeResponse accept(Long orderId) {
        return transitionStatus(orderId, OrderStatus.RECEIVED, OrderStatus.ACCEPTED, null);
    }

    @Transactional
    public OrderStatusChangeResponse reject(Long orderId, RejectOrderRequest request) {
        Long shopId = currentShopId();
        RepairOrder order = lockOwnedOrderForUpdate(orderId, shopId);

        guardStatus(order, OrderStatus.RECEIVED, OrderStatus.REJECTED);

        String previous = order.getStatus();
        order.reject(OrderStatus.REJECTED, request.reason());
        repairOrderRepository.save(order);

        recordHistoryAndPublish(order, previous, OrderStatus.REJECTED, request.reason());

        return new OrderStatusChangeResponse(orderId, previous, OrderStatus.REJECTED);
    }

    @Transactional
    public OrderStatusChangeResponse startRepair(Long orderId) {
        return transitionStatus(orderId, OrderStatus.ACCEPTED, OrderStatus.IN_REPAIR, null);
    }

    @Transactional
    public OrderStatusChangeResponse manualNoShow(Long orderId) {
        return transitionStatus(orderId, OrderStatus.ACCEPTED, OrderStatus.NO_SHOW, "수리점 수동 노쇼 처리");
    }

    @Transactional
    public OrderStatusChangeResponse completeRepair(Long orderId) {
        return transitionStatus(orderId, OrderStatus.IN_REPAIR, OrderStatus.REPAIR_DONE, null);
    }

    private OrderStatusChangeResponse transitionStatus(Long orderId, String fromStatus,
                                                         String toStatus, String note) {
        Long shopId = currentShopId();
        RepairOrder order = lockOwnedOrderForUpdate(orderId, shopId);

        guardStatus(order, fromStatus, toStatus);

        String previous = order.getStatus();
        order.changeStatus(toStatus);
        repairOrderRepository.save(order);

        recordHistoryAndPublish(order, previous, toStatus, note);

        return new OrderStatusChangeResponse(orderId, previous, toStatus);
    }

    private void guardStatus(RepairOrder order, String expected, String target) {
        if (!expected.equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    String.format("현재 상태(%s)에서 %s로 전이할 수 없습니다.", order.getStatus(), target));
        }
    }

    private void recordHistoryAndPublish(RepairOrder order, String previous, String changed, String note) {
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

    private List<String> filterImages(List<OrderImage> images, String type) {
        return images.stream()
                .filter(i -> type.equals(i.getImageType()))
                .map(OrderImage::getImageUrl)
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
