package com.swiftdispatch.notification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.swiftdispatch.notification.entity.Notification;
import com.swiftdispatch.notification.event.TrackingUpdatedEvent;
import com.swiftdispatch.notification.repository.NotificationRepository;
import com.swiftdispatch.notification.service.EmailService;
import com.swiftdispatch.notification.service.NotificationService;

@ExtendWith(MockitoExtension.class)
public class NotificationServiceTests {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private NotificationService notificationService;

    private TrackingUpdatedEvent sampleEvent;
    private Notification sampleNotification;

    @BeforeEach
    void setUp() {
        sampleEvent = new TrackingUpdatedEvent(
                "SDTEST12345", 101L, 1L, "Vijayawada Hub", 16.5062, 80.6480,
                "Origin Facility", "BOOKED", "Booking confirmed", LocalDateTime.now(), LocalDateTime.now().plusDays(3)
        );

        sampleNotification = new Notification(
                1L, "SDTEST12345", "Your shipment SDTEST12345 has been booked successfully at Vijayawada Hub.",
                "BOOKED", "SKIPPED"
        );
        sampleNotification.setId(1L);
    }

    @Test
    @DisplayName("Test 1: Process TrackingUpdated Event with Unconfigured Email (Status is SKIPPED)")
    void testProcessTrackingUpdatedWithUnconfiguredEmail() {
        when(notificationRepository.existsByTrackingNumberAndNotificationType("SDTEST12345", "BOOKED")).thenReturn(false);
        when(emailService.sendEmail(anyString(), anyString(), anyString())).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Notification result = notificationService.processTrackingUpdated(sampleEvent);

        assertNotNull(result);
        assertEquals("BOOKED", result.getNotificationType());
        assertEquals("SKIPPED", result.getDeliveryStatus());
        assertFalse(result.isRead());
        verify(notificationRepository, times(1)).save(any(Notification.class));
    }

    @Test
    @DisplayName("Test 2: Process TrackingUpdated Event with Successful Email (Status is SENT)")
    void testProcessTrackingUpdatedWithSentEmail() {
        when(notificationRepository.existsByTrackingNumberAndNotificationType("SDTEST12345", "BOOKED")).thenReturn(false);
        when(emailService.sendEmail(anyString(), anyString(), anyString())).thenReturn(true);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Notification result = notificationService.processTrackingUpdated(sampleEvent);

        assertNotNull(result);
        assertEquals("SENT", result.getDeliveryStatus());
        assertNotNull(result.getSentAt());
    }

    @Test
    @DisplayName("Test 3: Duplicate Event Deduplication (Ignored)")
    void testDuplicateEventDeduplication() {
        when(notificationRepository.existsByTrackingNumberAndNotificationType("SDTEST12345", "BOOKED")).thenReturn(true);

        Notification result = notificationService.processTrackingUpdated(sampleEvent);

        assertNull(result); // Ignored, no duplicate saved
        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    @DisplayName("Test 4: Mark Notification As Read")
    void testMarkAsRead() {
        sampleNotification.setRead(false);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(sampleNotification));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Notification result = notificationService.markAsRead(1L);

        assertNotNull(result);
        assertTrue(result.isRead());
    }
}
