package com.aero.dao.impl;

import com.aero.dao.BillingHistoryDAO;
import com.aero.pojo.BillingStatusHistoryPOJO;
import com.aero.util.SqlErrorHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class BillingHistoryDAOImpl implements BillingHistoryDAO {

    @Override
    public void insert(Connection conn, BillingStatusHistoryPOJO h) {
        String sql = "INSERT INTO billing_status_history (billing_id, from_status, to_status, changed_at, changed_by, reason) " +
                     "VALUES (?, ?, ?, now(), ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, h.getBillingId());
            ps.setString(2, h.getFromStatus());
            ps.setString(3, h.getToStatus());
            if (h.getChangedBy() != null) ps.setLong(4, h.getChangedBy()); else ps.setNull(4, java.sql.Types.BIGINT);
            ps.setString(5, h.getReason());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to insert billing status history");
        }
    }

    @Override
    public List<BillingStatusHistoryPOJO> listByBilling(Connection conn, Long billingId) {
        String sql = "SELECT h.id, h.billing_id, h.from_status, h.to_status, h.changed_at, h.changed_by, u.name as changer_name, h.reason " +
                     "FROM billing_status_history h " +
                     "LEFT JOIN users u ON u.id = h.changed_by " +
                     "WHERE h.billing_id = ? ORDER BY h.changed_at ASC";
        List<BillingStatusHistoryPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, billingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BillingStatusHistoryPOJO h = new BillingStatusHistoryPOJO();
                    h.setId(rs.getLong("id"));
                    h.setBillingId(rs.getLong("billing_id"));
                    h.setFromStatus(rs.getString("from_status"));
                    h.setToStatus(rs.getString("to_status"));
                    Timestamp cTs = rs.getTimestamp("changed_at");
                    if (cTs != null) h.setChangedAt(cTs.toLocalDateTime());
                    long cb = rs.getLong("changed_by");
                    if (!rs.wasNull()) h.setChangedBy(cb);
                    h.setChangerName(rs.getString("changer_name"));
                    h.setReason(rs.getString("reason"));
                    list.add(h);
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to list billing history");
        }
    }
}
