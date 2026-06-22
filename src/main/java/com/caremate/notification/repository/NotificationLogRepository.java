package com.caremate.notification.repository;

import com.caremate.notification.domain.NotificationLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NotificationLogRepository extends MongoRepository<NotificationLog, String> {

    List<NotificationLog> findByNotificationIdOrderByAttemptAsc(Long notificationId);
}
