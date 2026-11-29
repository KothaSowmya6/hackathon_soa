package com.swiftdispatch.notification.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.swiftdispatch.notification.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByTrackingNumberOrderByCreatedAtDesc(String trackingNumber);

    List<Notification> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Notification> findAllByOrderByCreatedAtDesc();

    boolean existsByTrackingNumberAndNotificationType(String trackingNumber, String notificationType);

    boolean existsByTrackingNumberAndNotificationTypeAndMessage(String trackingNumber, String notificationType, String message);
}
