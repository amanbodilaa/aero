package com.aero.dao.impl;

import com.aero.dao.UserDAO;
import com.aero.pojo.UserPOJO;
import com.aero.util.SqlErrorHandler;
import com.aero.util.SqlText;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class UserDAOImpl implements UserDAO {

    @Override
    public Long insert(Connection conn, UserPOJO user, String plainPassword) {
        String sql = "INSERT INTO users (name, email, password_hash, role_id, status, created_by, updated_by) " +
                     "VALUES (?, ?, crypt(?, gen_salt('bf', 8)), ?, ?, ?, ?) RETURNING id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, plainPassword);
            ps.setShort(4, user.getRoleId());
            ps.setString(5, user.getStatus() != null ? user.getStatus() : "Active");
            if (user.getCreatedBy() != null) ps.setLong(6, user.getCreatedBy()); else ps.setNull(6, java.sql.Types.BIGINT);
            if (user.getUpdatedBy() != null) ps.setLong(7, user.getUpdatedBy()); else ps.setNull(7, java.sql.Types.BIGINT);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Long id = rs.getLong(1);
                    user.setId(id);
                    return id;
                }
            }
            throw new SQLException("Failed to return generated user id");
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to create user");
        }
    }

    @Override
    public UserPOJO findByEmail(Connection conn, String email) {
        String sql = "SELECT u.id, u.name, u.email, u.password_hash, u.role_id, r.name as role_name, " +
                     "u.status, u.last_login_at, u.created_at, u.created_by, u.updated_at, u.updated_by " +
                     "FROM users u JOIN roles r ON r.id = u.role_id WHERE u.email = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find user by email");
        }
    }

    @Override
    public UserPOJO findById(Connection conn, Long id) {
        String sql = "SELECT u.id, u.name, u.email, u.password_hash, u.role_id, r.name as role_name, " +
                     "u.status, u.last_login_at, u.created_at, u.created_by, u.updated_at, u.updated_by " +
                     "FROM users u JOIN roles r ON r.id = u.role_id WHERE u.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find user by id");
        }
    }

    @Override
    public List<UserPOJO> search(Connection conn, String term, int limit, int offset) {
        String filter = term != null ? term.trim() : "";
        String sql = "SELECT u.id, u.name, u.email, u.password_hash, u.role_id, r.name as role_name, " +
                     "u.status, u.last_login_at, u.created_at, u.created_by, u.updated_at, u.updated_by " +
                     "FROM users u JOIN roles r ON r.id = u.role_id " +
                     "WHERE u.name ILIKE ? ESCAPE '\\' OR u.email ILIKE ? ESCAPE '\\' OR r.name ILIKE ? ESCAPE '\\' " +
                     "ORDER BY u.id LIMIT ? OFFSET ?";
        List<UserPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String p = "%" + SqlText.escapeLike(filter) + "%";
            ps.setString(1, p);
            ps.setString(2, p);
            ps.setString(3, p);
            ps.setInt(4, limit);
            ps.setInt(5, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to search users");
        }
    }

    @Override
    public int countSearch(Connection conn, String term) {
        String filter = term != null ? term.trim() : "";
        String sql = "SELECT count(*) FROM users u JOIN roles r ON r.id = u.role_id " +
                     "WHERE u.name ILIKE ? ESCAPE '\\' OR u.email ILIKE ? ESCAPE '\\' OR r.name ILIKE ? ESCAPE '\\'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String p = "%" + SqlText.escapeLike(filter) + "%";
            ps.setString(1, p);
            ps.setString(2, p);
            ps.setString(3, p);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to count users");
        }
    }

    @Override
    public void update(Connection conn, UserPOJO user) {
        String sql = "UPDATE users SET name = ?, role_id = ?, updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setShort(2, user.getRoleId());
            if (user.getUpdatedBy() != null) ps.setLong(3, user.getUpdatedBy()); else ps.setNull(3, java.sql.Types.BIGINT);
            ps.setLong(4, user.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to update user");
        }
    }

    @Override
    public void setStatus(Connection conn, Long id, String status, Long updatedBy) {
        String sql = "UPDATE users SET status = ?, updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            if (updatedBy != null) ps.setLong(2, updatedBy); else ps.setNull(2, java.sql.Types.BIGINT);
            ps.setLong(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to update user status");
        }
    }

    @Override
    public void updateLastLogin(Connection conn, Long id) {
        String sql = "UPDATE users SET last_login_at = now() WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to update user last login");
        }
    }

    @Override
    public boolean verifyPassword(Connection conn, String email, String plainPassword) {
        String sql = "SELECT id FROM users WHERE email = ? AND password_hash = crypt(?, password_hash)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, plainPassword);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to verify password");
        }
    }

    @Override
    public void setPassword(Connection conn, Long id, String plainPassword, Long updatedBy) {
        String sql = "UPDATE users SET password_hash = crypt(?, gen_salt('bf', 8)), updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, plainPassword);
            if (updatedBy != null) ps.setLong(2, updatedBy); else ps.setNull(2, java.sql.Types.BIGINT);
            ps.setLong(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to set user password");
        }
    }

    private UserPOJO mapRow(ResultSet rs) throws SQLException {
        UserPOJO u = new UserPOJO();
        u.setId(rs.getLong("id"));
        u.setName(rs.getString("name"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRoleId(rs.getShort("role_id"));
        u.setRoleName(rs.getString("role_name"));
        u.setStatus(rs.getString("status"));
        Timestamp loginTs = rs.getTimestamp("last_login_at");
        if (loginTs != null) u.setLastLoginAt(loginTs.toLocalDateTime());
        Timestamp cTs = rs.getTimestamp("created_at");
        if (cTs != null) u.setCreatedAt(cTs.toLocalDateTime());
        long cb = rs.getLong("created_by");
        if (!rs.wasNull()) u.setCreatedBy(cb);
        Timestamp uTs = rs.getTimestamp("updated_at");
        if (uTs != null) u.setUpdatedAt(uTs.toLocalDateTime());
        long ub = rs.getLong("updated_by");
        if (!rs.wasNull()) u.setUpdatedBy(ub);
        return u;
    }
}
