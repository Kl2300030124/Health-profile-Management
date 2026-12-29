package com.hms.notification;

import com.hms.notification.dto.NotificationRequest;
import com.hms.notification.model.Notification;
import com.hms.notification.repository.NotificationRepository;
import com.hms.notification.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationServiceTest {

    private NotificationRepository notificationRepository;
    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationRepository = Mockito.mock(NotificationRepository.class);
        notificationService = new NotificationService(notificationRepository);
    }

    @Test
    void sendAndMarkAsReadPersistsNotification() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            if (n.getId() == null) n.setId(15L);
            return n;
        });

        NotificationRequest req = new NotificationRequest();
        req.setRecipientPatientId(1L);
        req.setRecipientEmail("rohan@example.com");
        req.setChannel("EMAIL");
        req.setNotificationType("PRESCRIPTION_ISSUED");
        req.setSubject("Prescription Ready");
        req.setMessage("Your prescription is ready.");

        Notification sent = notificationService.send(req);
        assertEquals("SENT", sent.getStatus());
        assertNull(sent.getReadAt());

        when(notificationRepository.findById(15L)).thenReturn(Optional.of(sent));
        Notification read = notificationService.markAsRead(15L);
        assertEquals("READ", read.getStatus());
        assertNotNull(read.getReadAt());
    }
}
