package com.caremate.notification.listener;

import com.caremate.notification.domain.Notification;
import com.caremate.notification.event.NoShowEvent;
import com.caremate.notification.event.NotificationEvent;
import com.caremate.notification.event.OrderAcceptedEvent;
import com.caremate.notification.event.OrderRejectedEvent;
import com.caremate.notification.event.PaymentCompletedEvent;
import com.caremate.notification.event.PaymentRequestedEvent;
import com.caremate.notification.service.NotificationService;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.event.OrderStatusChangedEvent;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.entity.Payment;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.repair.entity.RepairReport;
import com.caremate.repair.repository.RepairReportRepository;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * ShopOrderService, NoShowScheduler, PaymentConfirmService 등에서 발행하는
 * OrderStatusChangedEvent 를 받아 NotificationService 로 직접 라우팅하는 단일 브릿지.
 *
 * <h3>매핑 (v2.3 SSOT 14.3 기준)</h3>
 * <table>
 *   <tr><th>전이</th><th>NotificationEvent</th><th>수신자</th></tr>
 *   <tr><td>RECEIVED → ACCEPTED</td><td>OrderAcceptedEvent</td><td>고객</td></tr>
 *   <tr><td>RECEIVED → REJECTED</td><td>OrderRejectedEvent</td><td>고객</td></tr>
 *   <tr><td>ACCEPTED → NO_SHOW</td><td>NoShowEvent × 2</td><td>고객 + 수리점</td></tr>
 *   <tr><td>IN_REPAIR → REPAIR_DONE</td><td>PaymentRequestedEvent</td><td>고객</td></tr>
 *   <tr><td>REPAIR_DONE → PAYMENT_COMPLETED</td><td>PaymentCompletedEvent</td><td>수리점</td></tr>
 * </table>
 *
 * RECEIVED 신규 생성 (ORDER_RECEIVED) 알림은 Part 2 영역이라 여기서 처리하지 않는다.
 *
 * <h3>트랜잭션</h3>
 * publisher TX 가 정상 커밋된 뒤에만 발화되도록 {@code AFTER_COMMIT} 사용.
 * 롤백 시 알림은 발송되지 않는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderStatusNotificationBridgeListener {

    private final RepairOrderRepository repairOrderRepository;
    private final RepairShopRepository repairShopRepository;
    private final RepairReportRepository repairReportRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationService notificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handle(OrderStatusChangedEvent event) {
        log.info("[알림 브릿지] 상태 변경 이벤트 수신. orderId={}, {} -> {}",
                event.getOrderId(), event.getPreviousStatus(), event.getChangedStatus());

        RepairOrder order = repairOrderRepository.findById(event.getOrderId()).orElse(null);
        if (order == null) {
            log.warn("[알림 브릿지] 주문 없음. orderId={}", event.getOrderId());
            return;
        }

        RepairShop shop = repairShopRepository.findById(order.getRepairShopId()).orElse(null);
        String shopName = shop != null ? shop.getShopName() : "수리점";
        String shopAddress = shop != null ? shop.getAddress() : "";
        Long shopMemberId = shop != null ? shop.getMemberId() : null;

        OrderStatus changedStatus = event.getChangedStatus();

        if (changedStatus == OrderStatus.ACCEPTED) {
            saveAndSend(new OrderAcceptedEvent(
                    order.getMemberId(),
                    order.getId(),
                    order.getOrderNo(),
                    shopName,
                    shopAddress,
                    order.getReservedVisitAt()
            ));
            return;
        }

        if (changedStatus == OrderStatus.REJECTED) {
            saveAndSend(new OrderRejectedEvent(
                    order.getMemberId(),
                    order.getId(),
                    order.getOrderNo(),
                    order.getRejectedReason() != null ? order.getRejectedReason() : event.getNote()
            ));
            return;
        }

        if (changedStatus == OrderStatus.NO_SHOW) {
            // 1) 고객 알림
            saveAndSend(new NoShowEvent(
                    order.getMemberId(),
                    order.getId(),
                    order.getOrderNo(),
                    shopName,
                    order.getReservedVisitAt()
            ));
            // 2) 수리점 알림
            if (shopMemberId != null) {
                saveAndSend(new NoShowEvent(
                        shopMemberId,
                        order.getId(),
                        order.getOrderNo(),
                        shopName,
                        order.getReservedVisitAt()
                ));
            } else {
                log.warn("[알림 브릿지] NO_SHOW: 수리점 memberId 미확인. orderId={}", order.getId());
            }
            return;
        }

        if (changedStatus == OrderStatus.REPAIR_DONE) {
            int totalRepairCost = repairReportRepository.findByRepairOrderId(order.getId())
                    .map(RepairReport::getTotalRepairCost)
                    .orElseGet(() -> {
                        log.warn("[알림 브릿지] REPAIR_DONE: RepairReport 미존재. totalRepairCost=0. orderId={}",
                                order.getId());
                        return 0;
                    });

            saveAndSend(new PaymentRequestedEvent(
                    order.getMemberId(),
                    order.getId(),
                    order.getOrderNo(),
                    totalRepairCost
            ));
            return;
        }

        if (changedStatus == OrderStatus.PAYMENT_COMPLETED) {
            if (shopMemberId == null) {
                log.warn("[알림 브릿지] PAYMENT_COMPLETED: 수리점 memberId 미확인 — 알림 미발송. orderId={}",
                        order.getId());
                return;
            }
            // ↓ 버그 픽스: RepairReport 가 아닌 Payment 에서 실제 결제 금액을 가져온다.
            int totalPaidAmount = paymentRepository.findByRepairOrderId(order.getId())
                    .map(Payment::getTotalPaidAmount)
                    .orElseGet(() -> {
                        log.warn("[알림 브릿지] PAYMENT_COMPLETED: Payment row 미존재. totalPaidAmount=0. orderId={}",
                                order.getId());
                        return 0;
                    });

            saveAndSend(new PaymentCompletedEvent(
                    shopMemberId,
                    order.getId(),
                    order.getOrderNo(),
                    totalPaidAmount
            ));
            return;
        }

        // IN_REPAIR / CLAIM_REQUESTED / CLAIM_COMPLETED / RECEIVED — 인앱 알림 매핑 없음
        log.debug("[알림 브릿지] 알림 매핑 없음. orderId={}, changedStatus={}",
                event.getOrderId(), changedStatus);
    }

    /**
     * NotificationService.create() 는 @Transactional 이므로 AFTER_COMMIT 컨텍스트에서
     * 새 TX 를 열어 INSERT 한다. dispatch() 는 TX 와 무관하게 SSE 푸시 + Mongo 로그.
     * 예외가 나면 로그만 남기고 다음 이벤트로 진행 (한 알림 실패가 다른 알림 막지 않도록).
     */
    private void saveAndSend(NotificationEvent event) {
        try {
            Notification notification = notificationService.create(event);
            notificationService.dispatch(notification);
            log.info("[알림 브릿지] 알림 저장/발송 완료. id={}, type={}, recipientMemberId={}, orderId={}",
                    notification.getId(), event.type(), event.recipientMemberId(), event.repairOrderId());
        } catch (Exception e) {
            log.error("[알림 브릿지] 알림 저장/발송 실패. type={}, recipientMemberId={}, orderId={}, error={}",
                    event.type(), event.recipientMemberId(), event.repairOrderId(), e.getMessage(), e);
        }
    }
}