package com.aero.test.bo;

import com.aero.bo.NotificationBO;
import com.aero.enums.NotificationType;
import com.aero.pojo.NotificationPOJO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class NotificationBOTest {

    @Test
    @DisplayName("NotificationBO: toPojo and fromPojo bidirectional mapping")
    public void testNotificationMapping() {
        NotificationBO bo = new NotificationBO();
        bo.setId(10L);
        bo.setUserId(3L);
        bo.setLeaseId(5L);
        bo.setLeaseCode("LSE-0005");
        bo.setNotificationType(NotificationType.UPCOMING_7);
        bo.setEventDate(LocalDate.now());
        bo.setMessage("Lease LSE-0005 ends in 7 days");
        bo.setRead(false);

        NotificationPOJO pojo = bo.toPojo();
        assertEquals(10L, pojo.getId());
        assertEquals("LSE-0005", pojo.getLeaseCode());
        assertEquals("Upcoming-7", pojo.getNotificationType());
        assertFalse(pojo.isRead());

        NotificationBO restored = NotificationBO.fromPojo(pojo);
        assertEquals(bo.getId(), restored.getId());
        assertEquals(bo.getLeaseCode(), restored.getLeaseCode());
        assertEquals(bo.getNotificationType(), restored.getNotificationType());
        assertEquals(bo.getMessage(), restored.getMessage());
    }

    @Test
    @DisplayName("NotificationBO: fromPojo handles null gracefully")
    public void testFromPojoNull() {
        assertNull(NotificationBO.fromPojo(null));
    }
}
