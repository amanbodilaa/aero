package com.aero.dao.impl;

import com.aero.dao.CustomerDAO;
import com.aero.pojo.CustomerPOJO;
import com.aero.util.SqlErrorHandler;
import com.aero.util.SqlText;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAOImpl implements CustomerDAO {

    @Override
    public String insert(Connection conn, CustomerPOJO c) {
        String sql = "INSERT INTO customers (name, contact_person, email, phone, address, status, created_by, updated_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id, code";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getName());
            ps.setString(2, c.getContactPerson());
            ps.setString(3, c.getEmail());
            ps.setString(4, c.getPhone());
            ps.setString(5, c.getAddress());
            ps.setString(6, c.getStatus() != null ? c.getStatus() : "Active");
            if (c.getCreatedBy() != null) ps.setLong(7, c.getCreatedBy()); else ps.setNull(7, java.sql.Types.BIGINT);
            if (c.getUpdatedBy() != null) ps.setLong(8, c.getUpdatedBy()); else ps.setNull(8, java.sql.Types.BIGINT);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    c.setId(rs.getLong("id"));
                    c.setCode(rs.getString("code"));
                    return c.getCode();
                }
            }
            throw new SQLException("Failed to return generated customer code");
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to create customer");
        }
    }

    @Override
    public CustomerPOJO findById(Connection conn, Long id) {
        String sql = "SELECT id, code, name, contact_person, email, phone, address, status, " +
                     "created_at, created_by, updated_at, updated_by FROM customers WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find customer by id");
        }
    }

    @Override
    public CustomerPOJO findByCode(Connection conn, String code) {
        String sql = "SELECT id, code, name, contact_person, email, phone, address, status, " +
                     "created_at, created_by, updated_at, updated_by FROM customers WHERE code = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find customer by code");
        }
    }

    @Override
    public List<CustomerPOJO> search(Connection conn, String term, int limit, int offset) {
        String filter = term != null ? term.trim() : "";
        String sql = "SELECT id, code, name, contact_person, email, phone, address, status, " +
                     "created_at, created_by, updated_at, updated_by FROM customers " +
                     "WHERE name ILIKE ? ESCAPE '\\' OR code ILIKE ? ESCAPE '\\' OR email ILIKE ? ESCAPE '\\' OR phone ILIKE ? ESCAPE '\\' " +
                     "ORDER BY code LIMIT ? OFFSET ?";
        List<CustomerPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String p = "%" + SqlText.escapeLike(filter) + "%";
            ps.setString(1, p);
            ps.setString(2, p);
            ps.setString(3, p);
            ps.setString(4, p);
            ps.setInt(5, limit);
            ps.setInt(6, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to search customers");
        }
    }

    @Override
    public int countSearch(Connection conn, String term) {
        String filter = term != null ? term.trim() : "";
        String sql = "SELECT count(*) FROM customers " +
                     "WHERE name ILIKE ? ESCAPE '\\' OR code ILIKE ? ESCAPE '\\' OR email ILIKE ? ESCAPE '\\' OR phone ILIKE ? ESCAPE '\\'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String p = "%" + SqlText.escapeLike(filter) + "%";
            ps.setString(1, p);
            ps.setString(2, p);
            ps.setString(3, p);
            ps.setString(4, p);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to count customers");
        }
    }

    @Override
    public void update(Connection conn, CustomerPOJO c) {
        String sql = "UPDATE customers SET name = ?, contact_person = ?, email = ?, phone = ?, address = ?, updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getName());
            ps.setString(2, c.getContactPerson());
            ps.setString(3, c.getEmail());
            ps.setString(4, c.getPhone());
            ps.setString(5, c.getAddress());
            if (c.getUpdatedBy() != null) ps.setLong(6, c.getUpdatedBy()); else ps.setNull(6, java.sql.Types.BIGINT);
            ps.setLong(7, c.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to update customer");
        }
    }

    @Override
    public void setStatus(Connection conn, Long id, String status, Long updatedBy) {
        String sql = "UPDATE customers SET status = ?, updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            if (updatedBy != null) ps.setLong(2, updatedBy); else ps.setNull(2, java.sql.Types.BIGINT);
            ps.setLong(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to update customer status");
        }
    }

    @Override
    public boolean hasOpenLease(Connection conn, Long customerId) {
        String sql = "SELECT 1 FROM leases WHERE customer_id = ? AND status <> 'Closed' LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to check customer open leases");
        }
    }

    private CustomerPOJO mapRow(ResultSet rs) throws SQLException {
        CustomerPOJO c = new CustomerPOJO();
        c.setId(rs.getLong("id"));
        c.setCode(rs.getString("code"));
        c.setName(rs.getString("name"));
        c.setContactPerson(rs.getString("contact_person"));
        c.setEmail(rs.getString("email"));
        c.setPhone(rs.getString("phone"));
        c.getAddress();
        c.setAddress(rs.getString("address"));
        c.setStatus(rs.getString("status"));
        Timestamp cTs = rs.getTimestamp("created_at");
        if (cTs != null) c.setCreatedAt(cTs.toLocalDateTime());
        long cb = rs.getLong("created_by");
        if (!rs.wasNull()) c.setCreatedBy(cb);
        Timestamp uTs = rs.getTimestamp("updated_at");
        if (uTs != null) c.setUpdatedAt(uTs.toLocalDateTime());
        long ub = rs.getLong("updated_by");
        if (!rs.wasNull()) c.setUpdatedBy(ub);
        return c;
    }
}
