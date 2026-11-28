package com.aero.dao.impl;

import com.aero.dao.JobDAO;
import com.aero.util.SqlErrorHandler;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class JobDAOImpl implements JobDAO {

    @Override
    public int refreshStatuses(Connection conn, LocalDate today) {
        String sql = "SELECT fn_refresh_lease_statuses(?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(today));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to run lease status refresh job");
        }
    }

    @Override
    public int generateNotifications(Connection conn, LocalDate today) {
        String sql = "SELECT fn_generate_lease_notifications(?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(today));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to run lease notifications generation job");
        }
    }
}
