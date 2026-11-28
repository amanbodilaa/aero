package com.aero.service;

import com.aero.dao.NotificationDAO;
import com.aero.dao.impl.NotificationDAOImpl;
import com.aero.enums.Permission;
import com.aero.pojo.NotificationPOJO;
import com.aero.util.Session;
import com.aero.util.TransactionManager;

import java.util.List;

public class NotificationService {
    private final NotificationDAO notificationDAO = new NotificationDAOImpl();
    private final AuditService auditService = new AuditService();

    public List<NotificationPOJO> listUnread(int limit, int offset) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.NOTIFICATION_VIEW);
            return notificationDAO.listUnread(conn, Session.getUserId(), limit, offset);
        });
    }

    public int countUnread() {
        if (!Session.isLoggedIn()) return 0;
        try {
            return TransactionManager.run(conn -> notificationDAO.countUnread(conn, Session.getUserId()));
        } catch (Exception e) {
            return 0;
        }
    }

    public void markRead(Long id) {
        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.NOTIFICATION_MARK_READ);
            notificationDAO.markRead(conn, id, Session.getUserId());
        });
    }

    public void markAllRead() {
        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.NOTIFICATION_MARK_READ);
            notificationDAO.markAllRead(conn, Session.getUserId());
        });
    }
}
