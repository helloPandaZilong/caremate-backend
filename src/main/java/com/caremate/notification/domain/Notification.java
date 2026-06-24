package com.caremate.notification.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** notifications 테이블 — MD 9.3 notifications. */
@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notifications_member_created", columnList = "member_id, created_at"),
        @Index(name = "idx_notifications_member_unread", columnList = "member_id, is_read, created_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "repair_order_id")
    private Long repairOrderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 50)
    private NotificationType type;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    private Notification(Long memberId, Long repairOrderId, NotificationType type, String message) {
        this.memberId = memberId;
        this.repairOrderId = repairOrderId;
        this.type = type;
        this.message = message;
        this.read = false;
        this.createdAt = LocalDateTime.now();
    }

    public static Notification create(Long memberId, Long repairOrderId, NotificationType type, String message) {
        return Notification.builder()
                .memberId(memberId)
                .repairOrderId(repairOrderId)
                .type(type)
                .message(message)
                .build();
    }

    public void markRead() {
        this.read = true;
    }
}
