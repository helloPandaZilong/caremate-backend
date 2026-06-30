package com.caremate.notification.repository;

import com.caremate.notification.domain.Notification;
import com.caremate.notification.domain.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByMemberIdOrderByCreatedAtDesc(Long memberId, Pageable pageable);

    List<Notification> findByMemberIdAndIdGreaterThanOrderByIdAsc(Long memberId, Long lastEventId);

    long countByMemberIdAndReadFalse(Long memberId);

    Optional<Notification> findByIdAndMemberId(Long id, Long memberId);

    boolean existsByMemberIdAndRepairOrderIdAndType(
            Long memberId,
            Long repairOrderId,
            NotificationType type
    );

}
