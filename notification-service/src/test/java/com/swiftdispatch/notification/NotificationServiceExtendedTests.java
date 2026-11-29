package com.swiftdispatch.notification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.swiftdispatch.notification.dto.NotificationRequest;
import com.swiftdispatch.notification.entity.Notification;
import com.swiftdispatch.notification.repository.NotificationRepository;
import com.swiftdispatch.notification.service.EmailService;
import com.swiftdispatch.notification.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class NotificationServiceExtendedTests {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    @DisplayName("Create notifications for all supported types generates meaningful messages")
    void createFromRequest_AllNotificationTypes() {
        List<String> types = List.of(
                "SHIPMENT_CREATED", "SHIPMENT_PICKED_UP", "IN_TRANSIT",
                "ARRIVED_AT_HUB", "OUT_FOR_DELIVERY", "DELIVERED",
                "FAILED_DELIVERY", "SHIPMENT_CANCELLED"
        );
        when(emailService.sendEmail(anyString(), anyString(), anyString())).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        for (String type : types) {
            NotificationRequest req = new NotificationRequest(5L, "SDNOTIF01", type, null, "Guntur Hub");
            Notification saved = notificationService.createFromRequest(req);
            assertNotNull(saved);
            assertEquals(type, saved.getNotificationType());
            assertTrue(saved.getMessage().contains("SDNOTIF01"));
            assertFalse(saved.isRead());
        }
    }

    @Test
    @DisplayName("Validation rejects invalid customerId, blank trackingNumber, and blank type")
    void createFromRequest_InvalidInputs_ThrowIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> notificationService.createFromRequest(new NotificationRequest(0L, "SD1", "IN_TRANSIT", null, null)));
        assertThrows(IllegalArgumentException.class,
                () -> notificationService.createFromRequest(new NotificationRequest(-5L, "SD1", "IN_TRANSIT", null, null)));
        assertThrows(IllegalArgumentException.class,
                () -> notificationService.createFromRequest(new NotificationRequest(1L, "   ", "IN_TRANSIT", null, null)));
        assertThrows(IllegalArgumentException.class,
                () -> notificationService.createFromRequest(new NotificationRequest(1L, "SD1", " ", null, null)));
    }

    @Test
    @DisplayName("IN_TRANSIT allows distinct checkpoint messages while rejecting identical duplicates")
    void createFromRequest_InTransitCheckpointDeduplication() {
        when(emailService.sendEmail(anyString(), anyString(), anyString())).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationRequest guntur = new NotificationRequest(5L, "SDTR1", "IN_TRANSIT", null, "Guntur");
        NotificationRequest ongole = new NotificationRequest(5L, "SDTR1", "IN_TRANSIT", null, "Ongole");

        when(notificationRepository.existsByTrackingNumberAndNotificationTypeAndMessage(
                eq("SDTR1"), eq("IN_TRANSIT"), contains("Guntur"))).thenReturn(false, true);
        when(notificationRepository.existsByTrackingNumberAndNotificationTypeAndMessage(
                eq("SDTR1"), eq("IN_TRANSIT"), contains("Ongole"))).thenReturn(false);

        assertNotNull(notificationService.createFromRequest(guntur));
        assertNull(notificationService.createFromRequest(guntur)); // exact duplicate ignored
        assertNotNull(notificationService.createFromRequest(ongole)); // different checkpoint saved
    }

    @Test
    @DisplayName("Mark as read enforces customer ownership and supports markAllAsReadForCustomer")
    void markAsRead_OwnershipAndMarkAll() {
        Notification n = new Notification(10L, "SDOWN1", "Msg", "SHIPMENT_CREATED", "SKIPPED");
        n.setId(77L);
        n.setRead(false);

        when(notificationRepository.findById(77L)).thenReturn(Optional.of(n));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(AccessDeniedException.class, () -> notificationService.markAsRead(77L, 99L, "CUSTOMER"));

        Notification read = notificationService.markAsRead(77L, 10L, "CUSTOMER");
        assertTrue(read.isRead());

        Notification n2 = new Notification(10L, "SDOWN2", "Msg2", "IN_TRANSIT", "SKIPPED");
        when(notificationRepository.findByCustomerIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(n, n2));
        when(notificationRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<Notification> allRead = notificationService.markAllAsReadForCustomer(10L);
        assertTrue(allRead.stream().allMatch(Notification::isRead));
    }

    @Test
    @DisplayName("Mark as read on missing notification ID throws IllegalStateException")
    void markAsRead_MissingId_Throws() {
        when(notificationRepository.findById(9999L)).thenReturn(Optional.empty());
        assertThrows(IllegalStateException.class, () -> notificationService.markAsRead(9999L, 10L, "CUSTOMER"));
    }
}
