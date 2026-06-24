package com.caremate.notification.domain;

import lombok.Builder;
import lombok.Getter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

/** notification_logs MongoDB 컬렉션 — MD 9.1, 11.8. */
@Document(collection = "notification_logs")
@Getter
public class NotificationLog {

    @Id
    private String id;

    @Indexed
    @Field("notification_id")
    private Long notificationId;

    @Indexed
    @Field("member_id")
    private Long memberId;

    @Field("repair_order_id")
    private Long repairOrderId;

    @Field("type")
    private String type;

    @Field("channel")
    private Channel channel;

    @Field("status")
    private Status status;

    @Field("attempt")
    private int attempt;

    @Field("error_message")
    private String errorMessage;

    @Field("logged_at")
    private LocalDateTime loggedAt;

    @Builder
    private NotificationLog(Long notificationId,
                            Long memberId,
                            Long repairOrderId,
                            String type,
                            Channel channel,
                            Status status,
                            int attempt,
                            String errorMessage) {
        this.notificationId = notificationId;
        this.memberId = memberId;
        this.repairOrderId = repairOrderId;
        this.type = type;
        this.channel = channel;
        this.status = status;
        this.attempt = attempt;
        this.errorMessage = errorMessage;
        this.loggedAt = LocalDateTime.now();
    }

    public enum Channel { SSE, SMS }
    public enum Status { SUCCESS, FAILED, RETRY, NO_EMITTER }
}
