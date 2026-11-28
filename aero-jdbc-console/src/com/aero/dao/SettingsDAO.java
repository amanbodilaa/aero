package com.aero.dao;

import java.sql.Connection;

public interface SettingsDAO {
    String getString(Connection conn, String key, String defaultValue);
    int getInt(Connection conn, String key, int defaultValue);
    boolean getBoolean(Connection conn, String key, boolean defaultValue);
}
