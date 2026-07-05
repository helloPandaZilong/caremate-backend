package com.caremate.notification.listener;

import com.caremate.notification.event.*;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.event.OrderStatusChangedEvent;
import com.caremate.order.repository.RepairOrderRepository;
import com.caremate.payment.repository.PaymentRepository;
import com.caremate.repair.repository.RepairReportRepository;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.repository.RepairShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class OrderStatusNotificationBridge {

    private final RepairOrderRepository repairOrderRepository;
    private final RepairShopRepository repairShopRepository;
    private final RepairReportRepository repairReportRepository;
    private final PaymentRepository paymentRepository;
    private final ApplicationEventPublisher eventPublisher;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT,
            fallbackExecution = true
    )
    public void handle(OrderStatusChangedEvent event) {
        RepairOrder order = repairOrderRepository.findById(event.getOrderId())
                .orElse(null);

        if (order == null) return;

        RepairShop shop = repairShopRepository.findById(order.getRepairShopId())
                .orElse(null);

        switch (event.getChangedStatus()) {
            case ACCEPTED -> publishAccepted(order, shop);
            case REJECTED -> publishRejected(order, event.getNote());
            case IN_REPAIR -> publishRepairStarted(order);
            case NO_SHOW -> publishNoShowToShop(order, shop);
            case REPAIR_DONE -> publishPaymentRequested(order);
            case PAYMENT_COMPLETED -> publishPaymentCompletedToShop(order, shop);
            default -> {
            }
        }
    }

    private void publishAccepted(RepairOrder order, RepairShop shop) {
        eventPublisher.publishEvent(new OrderAcceptedEvent(
                order.getMemberId(),
                order.getId(),
                order.getOrderNo(),
                shop != null ? shop.getShopName() : "수리점",
                shop != null ? shop.getAddress() : "",
                order.getReservedVisitAt()
        ));
    }

    private void publishRejected(RepairOrder order, String reason) {
        eventPublisher.publishEvent(new OrderRejectedEvent(
                order.getMemberId(),
                order.getId(),
                order.getOrderNo(),
                reason
        ));
    }

    private void publishRepairStarted(RepairOrder order) {
        eventPublisher.publishEvent(new RepairStartedEvent(
                order.getMemberId(),
                order.getId(),
                order.getOrderNo()
        ));
    }

    private void publishNoShowToShop(RepairOrder order, RepairShop shop) {
        String shopName = shop != null ? shop.getShopName() : "수리점";

        // 고객에게 노쇼 처리 완료 알림 발송
        eventPublisher.publishEvent(new NoShowEvent(
                order.getMemberId(),
                order.getId(),
                order.getOrderNo(),
                shopName,
                order.getReservedVisitAt()
        ));

        // 수리점에도 기존처럼 노쇼 처리 완료 알림 발송
        if (shop != null) {
            eventPublisher.publishEvent(new NoShowEvent(
                    shop.getMemberId(),
                    order.getId(),
                    order.getOrderNo(),
                    shopName,
                    order.getReservedVisitAt()
            ));
        }
    }

    private void publishPaymentRequested(RepairOrder order) {
        repairReportRepository.findByRepairOrderId(order.getId())
                .ifPresent(report -> eventPublisher.publishEvent(
                        new PaymentRequestedEvent(
                                order.getMemberId(),
                                order.getId(),
                                order.getOrderNo(),
                                report.getTotalRepairCost()
                        )
                ));
    }

    private void publishPaymentCompletedToShop(RepairOrder order, RepairShop shop) {
        if (shop == null) return;

        paymentRepository.findByRepairOrderId(order.getId())
                .ifPresent(payment -> eventPublisher.publishEvent(
                        new PaymentCompletedEvent(
                                shop.getMemberId(),
                                order.getId(),
                                order.getOrderNo(),
                                payment.getTotalPaidAmount()
                        )
                ));
    }
}