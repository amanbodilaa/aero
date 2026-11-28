package com.aero.dao.impl;

import com.aero.dao.ResetTokenDAO;
import com.aero.pojo.ResetTokenPOJO;
import com.aero.util.SqlErrorHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public class ResetTokenDAOImpl implements ResetTokenDAO {

    @Override
    public void insert(Connection conn, Long userId, String tokenHash, int expireMinutes) {
        String sql = "INSERT INTO password_reset_tokens (user_id, token_hash, created_at, expires_at) " +
                     "VALUES (?, ?, now(), now() + (? || ' minutes')::interval)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, tokenHash);
            ps.setInt(3, expireMinutes);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to create password reset token");
        }
    }

    @Override
    public ResetTokenPOJO findValidByHash(Connection conn, String tokenHash) {
        String sql = "SELECT id, user_id, token_hash, created_at, expires_at, used_at " +
                     "FROM password_reset_tokens " +
                     "WHERE token_hash = ? AND used_at IS NULL AND expires_at > now()";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ResetTokenPOJO t = new ResetTokenPOJO();
                    t.setId(rs.getLong("id"));
                    t.setUserId(rs.getLong("user_id"));
                    t.setTokenHash(rs.getString("token_hash"));
                    Timestamp cTs = rs.getTimestamp("created_at");
                    if (cTs != null) t.setCreatedAt(cTs.toLocalDateTime());
                    Timestamp eTs = rs.getTimestamp("expires_at");
                    if (eTs != null) t.setExpiresAt(eTs.toLocalDateTime());
                    Timestamp uTs = rs.getTimestamp("used_at");
                    if (uTs != null) t.setUsedAt(uTs.toLocalDateTime());
                    return t;
                }
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find valid reset token");
        }
    }

    @Override
    public void markUsed(Connection conn, Long tokenId) {
        String sql = "UPDATE password_reset_tokens SET used_at = now() WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tokenId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to mark token used");
        }
    }
}
