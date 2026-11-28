package com.aero.dao.impl;

import com.aero.dao.BillingCorrectionDAO;
import com.aero.pojo.BillingCorrectionPOJO;
import com.aero.util.SqlErrorHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class BillingCorrectionDAOImpl implements BillingCorrectionDAO {

    @Override
    public void insert(Connection conn, BillingCorrectionPOJO c) {
        String sql = "INSERT INTO billing_corrections (billing_id, reason, old_values, new_values, corrected_by, corrected_at) " +
                     "VALUES (?, ?, ?::jsonb, ?::jsonb, ?, now())";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, c.getBillingId());
            ps.setString(2, c.getReason());
            ps.setString(3, c.getOldValues() != null ? c.getOldValues() : "{}");
            ps.setString(4, c.getNewValues() != null ? c.getNewValues() : "{}");
            ps.setLong(5, c.getCorrectedBy());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to insert billing correction");
        }
    }

    @Override
    public List<BillingCorrectionPOJO> listByBilling(Connection conn, Long billingId) {
        String sql = "SELECT c.id, c.billing_id, c.reason, c.old_values::text as old_v, c.new_values::text as new_v, " +
                     "c.corrected_by, u.name as corrector_name, c.corrected_at " +
                     "FROM billing_corrections c " +
                     "JOIN users u ON u.id = c.corrected_by " +
                     "WHERE c.billing_id = ? ORDER BY c.corrected_at DESC";
        List<BillingCorrectionPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, billingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BillingCorrectionPOJO c = new BillingCorrectionPOJO();
                    c.setId(rs.getLong("id"));
                    c.setBillingId(rs.getLong("billing_id"));
                    c.setReason(rs.getString("reason"));
                    c.setOldValues(rs.getString("old_v"));
                    c.setNewValues(rs.getString("new_v"));
                    c.setCorrectedBy(rs.getLong("corrected_by"));
                    c.setCorrectorName(rs.getString("corrector_name"));
                    Timestamp ts = rs.getTimestamp("corrected_at");
                    if (ts != null) c.setCorrectedAt(ts.toLocalDateTime());
                    list.add(c);
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to list billing corrections");
        }
    }

    @Override
    public int countAll(Connection conn) {
        String sql = "SELECT count(*) FROM billing_corrections";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
            return 0;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to count billing corrections");
        }
    }
}
