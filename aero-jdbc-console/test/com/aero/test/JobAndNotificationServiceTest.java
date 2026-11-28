package com.aero.test;

import com.aero.pojo.NotificationPOJO;
import com.aero.service.JobService;
import com.aero.service.NotificationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class JobAndNotificationServiceTest extends TestBase {
    private final JobService jobService = new JobService();
    private final NotificationService notificationService = new NotificationService();

    @Test
    @DisplayName("Case 14: Daily jobs execution is idempotent and generates alerts")
    public void testDailyJobsExecution() {
        loginAsAdmin();
        LocalDate today = LocalDate.now();

        // First run
        JobService.JobResult res1 = jobService.runDaily(today);
        assertNotNull(res1);

        // Second run on same day should be idempotent (0 new notifications because of deduplication constraint)
        JobService.JobResult res2 = jobService.runDaily(today);
        assertEquals(0, res2.notificationsGenerated, "Subsequent run on same day should produce 0 duplicate notifications");
    }

    @Test
    @DisplayName("Notifications list and mark as read")
    public void testNotifications() {
        loginAsOperations();
        List<NotificationPOJO> list = notificationService.listUnread(10, 0);
        assertNotNull(list);

        if (!list.isEmpty()) {
            NotificationPOJO first = list.get(0);
            assertFalse(first.isRead());
            notificationService.markRead(first.getId());
        }
    }
}
