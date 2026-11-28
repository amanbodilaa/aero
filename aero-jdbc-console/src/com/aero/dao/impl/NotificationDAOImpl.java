package com.aero.dao.impl;

import com.aero.dao.NotificationDAO;
import com.aero.pojo.NotificationPOJO;
import com.aero.util.SqlErrorHandler;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAOImpl implements NotificationDAO {

    @Override
    public List<NotificationPOJO> listUnread(Connection conn, Long userId, int limit, int offset) {
        String sql = "SELECT n.id, n.user_id, n.lease_id, l.code as lease_code, n.notification_type, " +
                     "n.event_date, n.message, n.is_read, n.read_at, n.created_at " +
                     "FROM notifications n " +
                     "JOIN leases l ON l.id = n.lease_id " +
                     "WHERE n.user_id = ? AND n.is_read = false " +
                     "ORDER BY n.created_at DESC LIMIT ? OFFSET ?";
        List<NotificationPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, limit);
            ps.setInt(3, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NotificationPOJO n = new NotificationPOJO();
                    n.setId(rs.getLong("id"));
                    n.setUserId(rs.getLong("user_id"));
                    n.setLeaseId(rs.getLong("lease_id"));
                    n.setLeaseCode(rs.getString("lease_code"));
                    n.setNotificationType(rs.getString("notification_type"));
                    Date d = rs.getDate("event_date");
                    if (d != null) n.setEventDate(d.toLocalDate());
                    n.setMessage(rs.getString("message"));
                    n.setRead(rs.getBoolean("is_read"));
                    Timestamp rTs = rs.getTimestamp("read_at");
                    if (rTs != null) n.setReadAt(rTs.toLocalDateTime());
                    Timestamp cTs = rs.getTimestamp("created_at");
                    if (cTs != null) n.setCreatedAt(cTs.toLocalDateTime());
                    list.add(n);
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to list notifications");
        }
    }

    @Override
    public int countUnread(Connection conn, Long userId) {
        String sql = "SELECT count(*) FROM notifications WHERE user_id = ? AND is_read = false";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to count notifications");
        }
    }

    @Override
    public void markRead(Connection conn, Long id, Long userId) {
        String sql = "UPDATE notifications SET is_read = true, read_at = now() WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to mark notification as read");
        }
    }

    @Override
    public void markAllRead(Connection conn, Long userId) {
        String sql = "UPDATE notifications SET is_read = true, read_at = now() WHERE user_id = ? AND is_read = false";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to mark all notifications as read");
        }
    }
}
