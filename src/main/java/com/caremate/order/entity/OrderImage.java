package com.caremate.order.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * order_images 테이블 (ERD 4.7)
 * BEFORE_REPAIR: 2번이 접수 시 업로드 / AFTER_REPAIR: 수리점 리포트 작성 시 업로드
 * 4번은 접수 상세 조회에서 두 종류 모두 읽기만 한다.
 */
@Entity
@Table(name = "order_images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "repair_order_id", nullable = false)
    private Long repairOrderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "image_type", nullable = false, length = 20)
    private ImageType imageType;

    /** S3 object key (예: order-images/4/before_repair/uuid.jpg) */
    @Column(name = "image_url", nullable = false, length = 500)
    private String imageKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public enum ImageType {
        BEFORE_REPAIR, AFTER_REPAIR
    }
}
