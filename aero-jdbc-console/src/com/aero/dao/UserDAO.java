package com.aero.dao;

import com.aero.pojo.UserPOJO;
import java.sql.Connection;
import java.util.List;

public interface UserDAO {
    Long insert(Connection conn, UserPOJO user, String plainPassword);
    UserPOJO findByEmail(Connection conn, String email);
    UserPOJO findById(Connection conn, Long id);
    List<UserPOJO> search(Connection conn, String term, int limit, int offset);
    int countSearch(Connection conn, String term);
    void update(Connection conn, UserPOJO user);
    void setStatus(Connection conn, Long id, String status, Long updatedBy);
    void updateLastLogin(Connection conn, Long id);
    boolean verifyPassword(Connection conn, String email, String plainPassword);
    void setPassword(Connection conn, Long id, String plainPassword, Long updatedBy);
}
