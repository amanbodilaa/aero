package com.aero.dao;

import com.aero.pojo.NotificationPOJO;
import java.sql.Connection;
import java.util.List;

public interface NotificationDAO {
    List<NotificationPOJO> listUnread(Connection conn, Long userId, int limit, int offset);
    int countUnread(Connection conn, Long userId);
    void markRead(Connection conn, Long id, Long userId);
    void markAllRead(Connection conn, Long userId);
}
