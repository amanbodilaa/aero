package com.aero.dao.impl;

import com.aero.dao.AuditDAO;
import com.aero.pojo.AuditPOJO;
import com.aero.util.SqlErrorHandler;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AuditDAOImpl implements AuditDAO {

    @Override
    public void insert(Connection conn, AuditPOJO a) {
        String sql = "INSERT INTO audit_logs (occurred_at, user_id, user_name, role_name, action, entity_type, " +
                     "entity_id, entity_code, old_values, new_values, reason, ip_address) " +
                     "VALUES (now(), ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?, ?::inet)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (a.getUserId() != null) ps.setLong(1, a.getUserId()); else ps.setNull(1, java.sql.Types.BIGINT);
            ps.setString(2, a.getUserName() != null ? a.getUserName() : "System");
            ps.setString(3, a.getRoleName() != null ? a.getRoleName() : "System");
            ps.setString(4, a.getAction());
            ps.setString(5, a.getEntityType());
            if (a.getEntityId() != null) ps.setLong(6, a.getEntityId()); else ps.setNull(6, java.sql.Types.BIGINT);
            ps.setString(7, a.getEntityCode());
            ps.setString(8, a.getOldValues());
            ps.setString(9, a.getNewValues());
            ps.setString(10, a.getReason());
            ps.setString(11, a.getIpAddress() != null && !a.getIpAddress().isEmpty() ? a.getIpAddress() : null);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to record audit entry");
        }
    }

    @Override
    public List<AuditPOJO> search(Connection conn, Long userId, String entityType, String action, LocalDate fromDate, LocalDate toDate, int limit, int offset) {
        StringBuilder sb = new StringBuilder("SELECT id, occurred_at, user_id, user_name, role_name, action, entity_type, ")
            .append("entity_id, entity_code, old_values::text as old_v, new_values::text as new_v, reason, ip_address::text as ip ")
            .append("FROM audit_logs WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (userId != null) {
            sb.append("AND user_id = ? ");
            params.add(userId);
        }
        if (entityType != null && !entityType.trim().isEmpty()) {
            sb.append("AND entity_type = ? ");
            params.add(entityType.trim());
        }
        if (action != null && !action.trim().isEmpty()) {
            sb.append("AND action = ? ");
            params.add(action.trim());
        }
        if (fromDate != null) {
            sb.append("AND occurred_at >= ? ");
            params.add(Timestamp.valueOf(fromDate.atStartOfDay()));
        }
        if (toDate != null) {
            sb.append("AND occurred_at <= ? ");
            params.add(Timestamp.valueOf(toDate.plusDays(1).atStartOfDay()));
        }

        sb.append("ORDER BY occurred_at DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        List<AuditPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to search audit history");
        }
    }

    @Override
    public int countSearch(Connection conn, Long userId, String entityType, String action, LocalDate fromDate, LocalDate toDate) {
        StringBuilder sb = new StringBuilder("SELECT count(*) FROM audit_logs WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (userId != null) {
            sb.append("AND user_id = ? ");
            params.add(userId);
        }
        if (entityType != null && !entityType.trim().isEmpty()) {
            sb.append("AND entity_type = ? ");
            params.add(entityType.trim());
        }
        if (action != null && !action.trim().isEmpty()) {
            sb.append("AND action = ? ");
            params.add(action.trim());
        }
        if (fromDate != null) {
            sb.append("AND occurred_at >= ? ");
            params.add(Timestamp.valueOf(fromDate.atStartOfDay()));
        }
        if (toDate != null) {
            sb.append("AND occurred_at <= ? ");
            params.add(Timestamp.valueOf(toDate.plusDays(1).atStartOfDay()));
        }

        try (PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to count audit records");
        }
    }

    @Override
    public List<AuditPOJO> exportAll(Connection conn, Long userId, String entityType, String action, LocalDate fromDate, LocalDate toDate) {
        StringBuilder sb = new StringBuilder("SELECT id, occurred_at, user_id, user_name, role_name, action, entity_type, ")
            .append("entity_id, entity_code, old_values::text as old_v, new_values::text as new_v, reason, ip_address::text as ip ")
            .append("FROM audit_logs WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (userId != null) {
            sb.append("AND user_id = ? ");
            params.add(userId);
        }
        if (entityType != null && !entityType.trim().isEmpty()) {
            sb.append("AND entity_type = ? ");
            params.add(entityType.trim());
        }
        if (action != null && !action.trim().isEmpty()) {
            sb.append("AND action = ? ");
            params.add(action.trim());
        }
        if (fromDate != null) {
            sb.append("AND occurred_at >= ? ");
            params.add(Timestamp.valueOf(fromDate.atStartOfDay()));
        }
        if (toDate != null) {
            sb.append("AND occurred_at <= ? ");
            params.add(Timestamp.valueOf(toDate.plusDays(1).atStartOfDay()));
        }
        sb.append("ORDER BY occurred_at DESC");

        List<AuditPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to export audit logs");
        }
    }

    private AuditPOJO mapRow(ResultSet rs) throws SQLException {
        AuditPOJO a = new AuditPOJO();
        a.setId(rs.getLong("id"));
        Timestamp ts = rs.getTimestamp("occurred_at");
        if (ts != null) a.setOccurredAt(ts.toLocalDateTime());
        long uid = rs.getLong("user_id");
        if (!rs.wasNull()) a.setUserId(uid);
        a.setUserName(rs.getString("user_name"));
        a.setRoleName(rs.getString("role_name"));
        a.setAction(rs.getString("action"));
        a.setEntityType(rs.getString("entity_type"));
        long eid = rs.getLong("entity_id");
        if (!rs.wasNull()) a.setEntityId(eid);
        a.setEntityCode(rs.getString("entity_code"));
        a.setOldValues(rs.getString("old_v"));
        a.setNewValues(rs.getString("new_v"));
        a.setReason(rs.getString("reason"));
        a.setIpAddress(rs.getString("ip"));
        return a;
    }
}
