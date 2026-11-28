package com.aero.bo;

import com.aero.pojo.AuditPOJO;
import java.time.LocalDateTime;

public class AuditBO {
    private Long id;
    private LocalDateTime occurredAt;
    private Long userId;
    private String userName;
    private String roleName;
    private String action;
    private String entityType;
    private Long entityId;
    private String entityCode;
    private String oldValues;
    private String newValues;
    private String reason;
    private String ipAddress;

    public AuditPOJO toPojo() {
        AuditPOJO p = new AuditPOJO();
        p.setId(id);
        p.setOccurredAt(occurredAt);
        p.setUserId(userId);
        p.setUserName(userName);
        p.setRoleName(roleName);
        p.setAction(action);
        p.setEntityType(entityType);
        p.setEntityId(entityId);
        p.setEntityCode(entityCode);
        p.setOldValues(oldValues);
        p.setNewValues(newValues);
        p.setReason(reason);
        p.setIpAddress(ipAddress);
        return p;
    }

    public static AuditBO fromPojo(AuditPOJO p) {
        if (p == null) return null;
        AuditBO bo = new AuditBO();
        bo.setId(p.getId());
        bo.setOccurredAt(p.getOccurredAt());
        bo.setUserId(p.getUserId());
        bo.setUserName(p.getUserName());
        bo.setRoleName(p.getRoleName());
        bo.setAction(p.getAction());
        bo.setEntityType(p.getEntityType());
        bo.setEntityId(p.getEntityId());
        bo.setEntityCode(p.getEntityCode());
        bo.setOldValues(p.getOldValues());
        bo.setNewValues(p.getNewValues());
        bo.setReason(p.getReason());
        bo.setIpAddress(p.getIpAddress());
        return bo;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(LocalDateTime occurredAt) { this.occurredAt = occurredAt; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public Long getEntityId() { return entityId; }
    public void setEntityId(Long entityId) { this.entityId = entityId; }
    public String getEntityCode() { return entityCode; }
    public void setEntityCode(String entityCode) { this.entityCode = entityCode; }
    public String getOldValues() { return oldValues; }
    public void setOldValues(String oldValues) { this.oldValues = oldValues; }
    public String getNewValues() { return newValues; }
    public void setNewValues(String newValues) { this.newValues = newValues; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
}
