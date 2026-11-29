package com.swiftdispatch.notification;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.swiftdispatch.notification.entity.Notification;
import com.swiftdispatch.notification.repository.NotificationRepository;

@SpringBootTest
@Transactional
class NotificationRepositoryTests {

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    @DisplayName("Save, query by customer/tracking, and update read state")
    void repositoryCrudAndQueries() {
        Notification n = new Notification(42L, "SDDBNTF1", "Booked", "SHIPMENT_CREATED", "SKIPPED");
        Notification saved = notificationRepository.saveAndFlush(n);

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertFalse(saved.isRead());
        assertTrue(notificationRepository.existsByTrackingNumberAndNotificationType("SDDBNTF1", "SHIPMENT_CREATED"));

        List<Notification> byCust = notificationRepository.findByCustomerIdOrderByCreatedAtDesc(42L);
        assertEquals(1, byCust.size());

        saved.setRead(true);
        notificationRepository.saveAndFlush(saved);
        assertTrue(notificationRepository.findById(saved.getId()).orElseThrow().isRead());
    }
}
