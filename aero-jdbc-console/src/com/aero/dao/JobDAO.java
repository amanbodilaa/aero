package com.aero.dao;

import java.sql.Connection;
import java.time.LocalDate;

public interface JobDAO {
    int refreshStatuses(Connection conn, LocalDate today);
    int generateNotifications(Connection conn, LocalDate today);
}
