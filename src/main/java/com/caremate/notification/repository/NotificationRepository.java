package com.caremate.notification.repository;

import com.caremate.notification.domain.Notification;
import com.caremate.notification.domain.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Notification n SET n.read = true WHERE n.memberId = :memberId AND n.read = false")
    int markAllReadByMemberId(@Param("memberId") Long memberId);

}
