package com.caremate.order.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class OrderStatusChangedEvent extends ApplicationEvent {

    private final Long orderId;
    private final Long customerId;
    private final String previousStatus;
    private final String changedStatus;
    private final String note;

    public OrderStatusChangedEvent(Object source, Long orderId, Long customerId,
                                    String previousStatus, String changedStatus, String note) {
        super(source);
        this.orderId = orderId;
        this.customerId = customerId;
        this.previousStatus = previousStatus;
        this.changedStatus = changedStatus;
        this.note = note;
    }
}
