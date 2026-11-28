package com.aero.service;

import com.aero.dao.JobDAO;
import com.aero.dao.impl.JobDAOImpl;
import com.aero.enums.Permission;
import com.aero.util.JsonLite;
import com.aero.util.Session;
import com.aero.util.TransactionManager;

import java.time.LocalDate;

public class JobService {
    private final JobDAO jobDAO = new JobDAOImpl();
    private final AuditService auditService = new AuditService();

    public static class JobResult {
        public int statusChanges;
        public int notificationsGenerated;
    }

    public JobResult runDaily(LocalDate today) {
        return TransactionManager.run(conn -> {
            if (Session.isLoggedIn()) {
                auditService.checkPermission(conn, Permission.JOB_RUN);
            }

            LocalDate targetDate = today != null ? today : LocalDate.now();
            int changes = jobDAO.refreshStatuses(conn, targetDate);
            int notifications = jobDAO.generateNotifications(conn, targetDate);

            JobResult res = new JobResult();
            res.statusChanges = changes;
            res.notificationsGenerated = notifications;

            auditService.record(conn, "Run Daily Jobs", "System", null, null, null,
                JsonLite.create().put("date", targetDate.toString()).put("statuses_refreshed", changes).put("notifications_created", notifications).toJson(),
                "Daily status refresh and alert generation jobs executed");

            return res;
        });
    }
}
