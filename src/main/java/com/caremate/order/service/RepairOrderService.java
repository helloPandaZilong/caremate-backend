package com.caremate.order.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.util.FileUploadUtil;
import com.caremate.insurance.service.InsuranceSnapshotBuilder;
import com.caremate.notification.event.OrderReceivedEvent;
import com.caremate.order.dto.RepairOrderCreateRequest;
import com.caremate.order.dto.RepairOrderResponse;
import com.caremate.order.dto.RepairOrderSummaryResponse;
import com.caremate.order.dto.ReservationCountResponse;
import com.caremate.order.dto.StatusHistoryResponse;
import com.caremate.order.entity.OrderImage;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.OrderStatusHistory;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.OrderImageRepository;
import com.caremate.order.repository.OrderStatusHistoryRepository;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.repository.RepairShopRepository;
import com.caremate.shop.service.RepairShopService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RepairOrderService {

    private static final DateTimeFormatter PATH_FMT = DateTimeFormatter.ofPattern("yyyy/MM");
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 예약 인원 집계 대상 상태 — 수리점이 수락(ACCEPTED)한 이후 상태만 확정된 예약으로 카운트.
     * RECEIVED(수락 전 접수 대기)와 취소/거절/노쇼는 실제 방문으로 이어지지 않아 제외.
     */
    private static final Set<OrderStatus> RESERVATION_COUNT_INCLUDED_STATUSES = EnumSet.of(
            OrderStatus.ACCEPTED, OrderStatus.IN_REPAIR, OrderStatus.REPAIR_IMPOSSIBLE,
            OrderStatus.REPAIR_DONE, OrderStatus.PAYMENT_COMPLETED, OrderStatus.CLAIM_REQUESTED,
            OrderStatus.CLAIM_COMPLETED, OrderStatus.RECEIPT_UPLOADED);

    private final RepairOrderRepository repairOrderRepository;
    private final OrderImageRepository orderImageRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final RepairShopRepository repairShopRepository;
    private final RepairShopService repairShopService;
    private final InsuranceSnapshotBuilder snapshotBuilder;
    private final OrderNoGenerator orderNoGenerator;
    private final FileUploadUtil fileUploadUtil;

    /**
     * 비대면 A/S 접수 - 11.x / 9.3 규칙 준수.
     * 1) 센터 ACTIVE + 운영시간 검증
     * 2) 본인 ACTIVE 보험 스냅샷 동결
     * 3) repair_orders INSERT (status=RECEIVED)
     * 4) order_images INSERT (BEFORE_REPAIR)
     * 5) order_status_histories INSERT (NONE -> RECEIVED)
     */
    @Transactional
    public RepairOrderResponse create(Long memberId,
                                      RepairOrderCreateRequest req,
                                      List<MultipartFile> images) {
        if (req.getReservedVisitAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "방문 예약 일시는 현재 시각 이후여야 합니다.");
        }

        // 1) 센터 존재 + 운영시간 검증
        repairShopService.getActiveShopOrThrow(req.getRepairShopId());
        repairShopService.validateVisitTimeWithinOperatingHours(
                req.getRepairShopId(), req.getReservedVisitAt());

        // 2) 보험 스냅샷 동결
        String snapshotJson = snapshotBuilder.buildSnapshotJson(memberId, req.getPolicyIds());

        // 3) 접수 INSERT
        String orderNo = orderNoGenerator.generate();
        RepairOrder order = RepairOrder.builder()
                .memberId(memberId)
                .repairShopId(req.getRepairShopId())
                .orderNo(orderNo)
                .damageDescription(req.getDamageDescription())
                .reservedVisitAt(req.getReservedVisitAt())
                .insuranceSnapshot(snapshotJson)
                .status(OrderStatus.RECEIVED)
                .build();
        order = repairOrderRepository.save(order);

        // 4) 사진 업로드 + order_images INSERT
        List<OrderImage> savedImages = new ArrayList<>();
        if (images != null && !images.isEmpty()) {
            String basePath = "orders/" + LocalDateTime.now().format(PATH_FMT)
                    + "/" + order.getId() + "/before";
            for (MultipartFile file : images) {
                if (file == null || file.isEmpty()) continue;
                String url = fileUploadUtil.upload(file, basePath);
                OrderImage img = OrderImage.builder()
                        .repairOrderId(order.getId())
                        .imageType(OrderImage.ImageType.BEFORE_REPAIR)
                        .imageKey(url)
                        .build();
                savedImages.add(orderImageRepository.save(img));
            }
        }

        // 5) 상태 이력 INSERT (changedBy=memberId)
        statusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(order.getId())
                .previousStatus(OrderStatus.NONE)
                .changedStatus(OrderStatus.RECEIVED)
                .changedBy(memberId)
                .note("고객 비대면 접수")
                .build());

        RepairShop shop = repairShopRepository.findById(order.getRepairShopId())
                .orElse(null);

        String shopName = shop != null ? shop.getShopName() : null;

        if (shop != null) {
            // 고객 - 접수 완료 알림
            eventPublisher.publishEvent(new OrderReceivedEvent(
                    order.getMemberId(),
                    order.getId(),
                    order.getOrderNo(),
                    shop.getShopName(),
                    order.getReservedVisitAt()
            ));

            //수리점 - 신규 접수 알림
            eventPublisher.publishEvent(new OrderReceivedEvent(
                    shop.getMemberId(),
                    order.getId(),
                    order.getOrderNo(),
                    shop.getShopName(),
                    order.getReservedVisitAt()
            ));
        }

        return RepairOrderResponse.of(order, shopName, savedImages);
    }

    @Transactional(readOnly = true)
    public Page<RepairOrderSummaryResponse> findMyOrders(Long memberId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<RepairOrder> orders = repairOrderRepository
                .findAllByMemberIdOrderByCreatedAtDesc(memberId, pageable);

        Map<Long, String> shopNames = repairShopRepository.findAllById(
                orders.stream().map(RepairOrder::getRepairShopId).toList()
        ).stream().collect(Collectors.toMap(RepairShop::getId, RepairShop::getShopName));

        return orders.map(o -> RepairOrderSummaryResponse.of(o, shopNames.get(o.getRepairShopId())));
    }

    @Transactional(readOnly = true)
    public RepairOrderResponse findOne(Long memberId, Long orderId) {
        RepairOrder order = getOwnedOrThrow(memberId, orderId);
        List<OrderImage> images = orderImageRepository.findByRepairOrderId(orderId);
        String shopName = repairShopRepository.findById(order.getRepairShopId())
                .map(RepairShop::getShopName).orElse(null);
        return RepairOrderResponse.of(order, shopName, images);
    }

    /**
     * 고객 취소 - RECEIVED 상태에서만 가능. CANCELED 상태로 전이 + 이력 INSERT.
     */
    @Transactional
    public void cancel(Long memberId, Long orderId) {
        RepairOrder order = getOwnedOrThrow(memberId, orderId);
        if (!OrderStatus.CUSTOMER_CANCELABLE.contains(order.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "현재 상태에서는 취소할 수 없습니다: " + order.getStatus());
        }
        OrderStatus previous = order.getStatus();
        order.changeStatus(OrderStatus.CANCELED);
        statusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(order.getId())
                .previousStatus(previous)
                .changedStatus(OrderStatus.CANCELED)
                .changedBy(memberId)
                .note("고객 취소")
                .build());
    }

    /**
     * A/S 접수 시 예약 시간 선택 화면에서 사용 — 특정 수리점, 특정 방문 일시에
     * 이미 접수된(취소/거절/노쇼 제외) 예약 인원 수를 조회한다.
     */
    @Transactional(readOnly = true)
    public ReservationCountResponse countReservations(Long repairShopId, LocalDateTime reservedVisitAt) {
        repairShopService.getActiveShopOrThrow(repairShopId);
        long count = repairOrderRepository.countByRepairShopIdAndReservedVisitAtAndStatusIn(
                repairShopId, reservedVisitAt, RESERVATION_COUNT_INCLUDED_STATUSES);
        return new ReservationCountResponse(repairShopId, reservedVisitAt, count);
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> findStatusHistories(Long memberId, Long orderId) {
        getOwnedOrThrow(memberId, orderId); // 소유권 검증
        return statusHistoryRepository.findByRepairOrderIdOrderByChangedAtAsc(orderId).stream()
                .map(StatusHistoryResponse::from)
                .toList();
    }

    private RepairOrder getOwnedOrThrow(Long memberId, Long orderId) {
        return repairOrderRepository.findByIdAndMemberId(orderId, memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "A/S 접수 건을 찾을 수 없습니다: " + orderId));
    }
}
