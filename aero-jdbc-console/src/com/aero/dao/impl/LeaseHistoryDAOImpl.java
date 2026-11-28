package com.aero.dao.impl;

import com.aero.dao.LeaseHistoryDAO;
import com.aero.pojo.LeaseStatusHistoryPOJO;
import com.aero.util.SqlErrorHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class LeaseHistoryDAOImpl implements LeaseHistoryDAO {

    @Override
    public void insert(Connection conn, LeaseStatusHistoryPOJO h) {
        String sql = "INSERT INTO lease_status_history (lease_id, from_status, to_status, changed_at, changed_by, note) " +
                     "VALUES (?, ?, ?, now(), ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, h.getLeaseId());
            ps.setString(2, h.getFromStatus());
            ps.setString(3, h.getToStatus());
            if (h.getChangedBy() != null) ps.setLong(4, h.getChangedBy()); else ps.setNull(4, java.sql.Types.BIGINT);
            ps.setString(5, h.getNote());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to insert lease history");
        }
    }

    @Override
    public List<LeaseStatusHistoryPOJO> listByLease(Connection conn, Long leaseId) {
        String sql = "SELECT h.id, h.lease_id, h.from_status, h.to_status, h.changed_at, h.changed_by, u.name as changer_name, h.note " +
                     "FROM lease_status_history h " +
                     "LEFT JOIN users u ON u.id = h.changed_by " +
                     "WHERE h.lease_id = ? ORDER BY h.changed_at ASC";
        List<LeaseStatusHistoryPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, leaseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LeaseStatusHistoryPOJO h = new LeaseStatusHistoryPOJO();
                    h.setId(rs.getLong("id"));
                    h.setLeaseId(rs.getLong("lease_id"));
                    h.setFromStatus(rs.getString("from_status"));
                    h.setToStatus(rs.getString("to_status"));
                    Timestamp cTs = rs.getTimestamp("changed_at");
                    if (cTs != null) h.setChangedAt(cTs.toLocalDateTime());
                    long cb = rs.getLong("changed_by");
                    if (!rs.wasNull()) h.setChangedBy(cb);
                    h.setChangerName(rs.getString("changer_name"));
                    h.setNote(rs.getString("note"));
                    list.add(h);
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to list lease history");
        }
    }
}
