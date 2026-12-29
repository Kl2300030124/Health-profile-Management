package com.hms.notification.repository;

import com.hms.notification.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByRecipientPatientIdOrderBySentAtDesc(Long patientId);
    List<Notification> findByRecipientUserIdOrderBySentAtDesc(Long userId);
    List<Notification> findByRecipientEmailIgnoreCaseOrderBySentAtDesc(String email);
    List<Notification> findByNotificationTypeOrderBySentAtDesc(String notificationType);
    List<Notification> findByStatusOrderBySentAtDesc(String status);
    long countByRecipientPatientIdAndStatus(Long patientId, String status);
}
