package com.aero.bo;

import com.aero.enums.NotificationType;
import com.aero.pojo.NotificationPOJO;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class NotificationBO {
    private Long id;
    private Long userId;
    private Long leaseId;
    private String leaseCode;
    private NotificationType notificationType;
    private LocalDate eventDate;
    private String message;
    private boolean isRead;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;

    public NotificationPOJO toPojo() {
        NotificationPOJO p = new NotificationPOJO();
        p.setId(id);
        p.setUserId(userId);
        p.setLeaseId(leaseId);
        p.setLeaseCode(leaseCode);
        p.setNotificationType(notificationType != null ? notificationType.getValue() : null);
        p.setEventDate(eventDate);
        p.setMessage(message);
        p.setRead(isRead);
        p.setReadAt(readAt);
        p.setCreatedAt(createdAt);
        return p;
    }

    public static NotificationBO fromPojo(NotificationPOJO p) {
        if (p == null) return null;
        NotificationBO bo = new NotificationBO();
        bo.setId(p.getId());
        bo.setUserId(p.getUserId());
        bo.setLeaseId(p.getLeaseId());
        bo.setLeaseCode(p.getLeaseCode());
        bo.setNotificationType(p.getNotificationType() != null ? NotificationType.fromString(p.getNotificationType()) : null);
        bo.setEventDate(p.getEventDate());
        bo.setMessage(p.getMessage());
        bo.setRead(p.isRead());
        bo.setReadAt(p.getReadAt());
        bo.setCreatedAt(p.getCreatedAt());
        return bo;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getLeaseId() { return leaseId; }
    public void setLeaseId(Long leaseId) { this.leaseId = leaseId; }
    public String getLeaseCode() { return leaseCode; }
    public void setLeaseCode(String leaseCode) { this.leaseCode = leaseCode; }
    public NotificationType getNotificationType() { return notificationType; }
    public void setNotificationType(NotificationType notificationType) { this.notificationType = notificationType; }
    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }
    public LocalDateTime getReadAt() { return readAt; }
    public void setReadAt(LocalDateTime readAt) { this.readAt = readAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
