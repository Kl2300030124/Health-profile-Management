package com.hms.notification.controller;

import com.hms.notification.dto.NotificationRequest;
import com.hms.notification.model.Notification;
import com.hms.notification.service.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping
    public ResponseEntity<Notification> send(@RequestBody NotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.send(request));
    }

    @GetMapping
    public ResponseEntity<List<Notification>> list(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(notificationService.list(patientId, userId, email, type, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Notification> getById(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.getById(id));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<Notification>> getForPatient(@PathVariable Long patientId) {
        return ResponseEntity.ok(notificationService.list(patientId, null, null, null, null));
    }

    @GetMapping("/patient/{patientId}/unread-count")
    public ResponseEntity<Map<String, Object>> unreadCount(@PathVariable Long patientId) {
        return ResponseEntity.ok(notificationService.unreadCountForPatient(patientId));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Notification> markRead(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }

    @PatchMapping("/patient/{patientId}/read-all")
    public ResponseEntity<Map<String, Object>> markAllRead(@PathVariable Long patientId) {
        return ResponseEntity.ok(notificationService.markAllReadForPatient(patientId));
    }
}
