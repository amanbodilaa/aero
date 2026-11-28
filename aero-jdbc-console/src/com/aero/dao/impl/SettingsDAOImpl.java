package com.aero.dao.impl;

import com.aero.dao.SettingsDAO;
import com.aero.util.SqlErrorHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SettingsDAOImpl implements SettingsDAO {

    @Override
    public String getString(Connection conn, String key, String defaultValue) {
        String sql = "SELECT value #>> '{}' FROM app_settings WHERE key = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String val = rs.getString(1);
                    return val != null ? val : defaultValue;
                }
            }
            return defaultValue;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to read setting: " + key);
        }
    }

    @Override
    public int getInt(Connection conn, String key, int defaultValue) {
        String val = getString(conn, key, null);
        if (val == null) return defaultValue;
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    @Override
    public boolean getBoolean(Connection conn, String key, boolean defaultValue) {
        String val = getString(conn, key, null);
        if (val == null) return defaultValue;
        return Boolean.parseBoolean(val.trim());
    }
}
