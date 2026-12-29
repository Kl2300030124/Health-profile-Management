package com.hms.notification.service;

import com.hms.notification.dto.NotificationRequest;
import com.hms.notification.exception.ApiException;
import com.hms.notification.model.Notification;
import com.hms.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public Notification send(NotificationRequest req) {
        if (isBlank(req.getSubject()) || isBlank(req.getMessage())) {
            throw new ApiException(400, "subject and message are required");
        }
        Notification n = new Notification();
        n.setRecipientUserId(req.getRecipientUserId());
        n.setRecipientPatientId(req.getRecipientPatientId());
        n.setRecipientEmail(req.getRecipientEmail());
        n.setRecipientPhone(req.getRecipientPhone());
        n.setRecipientRole(req.getRecipientRole() != null ? req.getRecipientRole().toUpperCase() : "PATIENT");
        n.setChannel(!isBlank(req.getChannel()) ? req.getChannel().trim().toUpperCase() : "IN_APP");
        n.setNotificationType(!isBlank(req.getNotificationType()) ? req.getNotificationType().trim().toUpperCase() : "GENERAL");
        n.setSubject(req.getSubject().trim());
        n.setMessage(req.getMessage().trim());
        n.setReferenceId(req.getReferenceId());
        n.setStatus("SENT");
        n.setSentAt(LocalDateTime.now());

        Notification saved = notificationRepository.save(n);
        log.info("[NOTIFICATION DISPATCHED] channel={} type={} to={} subject={}",
                saved.getChannel(), saved.getNotificationType(),
                saved.getRecipientEmail() != null ? saved.getRecipientEmail() : "patientId=" + saved.getRecipientPatientId(),
                saved.getSubject());
        return saved;
    }

    public Notification getById(Long id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Notification not found with id: " + id));
    }

    public List<Notification> list(Long patientId, Long userId, String email, String type, String status) {
        if (patientId != null) return notificationRepository.findByRecipientPatientIdOrderBySentAtDesc(patientId);
        if (userId != null) return notificationRepository.findByRecipientUserIdOrderBySentAtDesc(userId);
        if (!isBlank(email)) return notificationRepository.findByRecipientEmailIgnoreCaseOrderBySentAtDesc(email.trim());
        if (!isBlank(type)) return notificationRepository.findByNotificationTypeOrderBySentAtDesc(type.trim().toUpperCase());
        if (!isBlank(status)) return notificationRepository.findByStatusOrderBySentAtDesc(status.trim().toUpperCase());
        return notificationRepository.findAll();
    }

    @Transactional
    public Notification markAsRead(Long id) {
        Notification n = getById(id);
        n.setStatus("READ");
        n.setReadAt(LocalDateTime.now());
        return notificationRepository.save(n);
    }

    @Transactional
    public Map<String, Object> markAllReadForPatient(Long patientId) {
        List<Notification> list = notificationRepository.findByRecipientPatientIdOrderBySentAtDesc(patientId);
        int count = 0;
        LocalDateTime now = LocalDateTime.now();
        for (Notification n : list) {
            if (!"READ".equals(n.getStatus())) {
                n.setStatus("READ");
                n.setReadAt(now);
                notificationRepository.save(n);
                count++;
            }
        }
        return Map.of("patientId", patientId, "markedReadCount", count);
    }

    public Map<String, Object> unreadCountForPatient(Long patientId) {
        long count = notificationRepository.countByRecipientPatientIdAndStatus(patientId, "SENT");
        return Map.of("patientId", patientId, "unreadCount", count);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
