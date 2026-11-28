package com.aero.dao.impl;

import com.aero.dao.BillingDAO;
import com.aero.pojo.BillingPOJO;
import com.aero.pojo.PendingBillingPOJO;
import com.aero.util.SqlErrorHandler;
import com.aero.util.SqlText;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BillingDAOImpl implements BillingDAO {

    @Override
    public String insert(Connection conn, BillingPOJO b) {
        String sql = "INSERT INTO billing_records (lease_id, period_start, period_end, amount, billing_date, status, expected_amount, created_by, updated_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id, code, variance";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, b.getLeaseId());
            ps.setDate(2, Date.valueOf(b.getPeriodStart()));
            ps.setDate(3, Date.valueOf(b.getPeriodEnd()));
            if (b.getAmount() != null) ps.setBigDecimal(4, b.getAmount()); else ps.setNull(4, java.sql.Types.NUMERIC);
            if (b.getBillingDate() != null) ps.setDate(5, Date.valueOf(b.getBillingDate())); else ps.setNull(5, java.sql.Types.DATE);
            ps.setString(6, b.getStatus() != null ? b.getStatus() : "Draft");
            if (b.getExpectedAmount() != null) ps.setBigDecimal(7, b.getExpectedAmount()); else ps.setNull(7, java.sql.Types.NUMERIC);
            if (b.getCreatedBy() != null) ps.setLong(8, b.getCreatedBy()); else ps.setNull(8, java.sql.Types.BIGINT);
            if (b.getUpdatedBy() != null) ps.setLong(9, b.getUpdatedBy()); else ps.setNull(9, java.sql.Types.BIGINT);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    b.setId(rs.getLong("id"));
                    b.setCode(rs.getString("code"));
                    b.setVariance(rs.getBigDecimal("variance"));
                    return b.getCode();
                }
            }
            throw new SQLException("Failed to return generated billing code");
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to create billing record");
        }
    }

    @Override
    public BillingPOJO findById(Connection conn, Long id) {
        String sql = "SELECT b.id, b.code, b.lease_id, l.code as lease_code, c.name as customer_name, " +
                     "b.period_start, b.period_end, b.amount, b.billing_date, b.status, b.expected_amount, " +
                     "b.variance, b.cancellation_reason, b.created_at, b.created_by, b.updated_at, b.updated_by " +
                     "FROM billing_records b " +
                     "JOIN leases l ON l.id = b.lease_id " +
                     "JOIN customers c ON c.id = l.customer_id " +
                     "WHERE b.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find billing record by id");
        }
    }

    @Override
    public BillingPOJO findByCode(Connection conn, String code) {
        String sql = "SELECT b.id, b.code, b.lease_id, l.code as lease_code, c.name as customer_name, " +
                     "b.period_start, b.period_end, b.amount, b.billing_date, b.status, b.expected_amount, " +
                     "b.variance, b.cancellation_reason, b.created_at, b.created_by, b.updated_at, b.updated_by " +
                     "FROM billing_records b " +
                     "JOIN leases l ON l.id = b.lease_id " +
                     "JOIN customers c ON c.id = l.customer_id " +
                     "WHERE b.code = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find billing record by code");
        }
    }

    @Override
    public List<BillingPOJO> search(Connection conn, String leaseCode, String status, int limit, int offset) {
        StringBuilder sb = new StringBuilder("SELECT b.id, b.code, b.lease_id, l.code as lease_code, c.name as customer_name, ")
            .append("b.period_start, b.period_end, b.amount, b.billing_date, b.status, b.expected_amount, ")
            .append("b.variance, b.cancellation_reason, b.created_at, b.created_by, b.updated_at, b.updated_by ")
            .append("FROM billing_records b ")
            .append("JOIN leases l ON l.id = b.lease_id ")
            .append("JOIN customers c ON c.id = l.customer_id WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (leaseCode != null && !leaseCode.trim().isEmpty()) {
            sb.append("AND l.code ILIKE ? ESCAPE '\\' ");
            params.add("%" + SqlText.escapeLike(leaseCode.trim()) + "%");
        }
        if (status != null && !status.trim().isEmpty()) {
            sb.append("AND b.status = ? ");
            params.add(status.trim());
        }
        sb.append("ORDER BY b.code LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        List<BillingPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to search billing records");
        }
    }

    @Override
    public int countSearch(Connection conn, String leaseCode, String status) {
        StringBuilder sb = new StringBuilder("SELECT count(*) FROM billing_records b ")
            .append("JOIN leases l ON l.id = b.lease_id WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (leaseCode != null && !leaseCode.trim().isEmpty()) {
            sb.append("AND l.code ILIKE ? ESCAPE '\\' ");
            params.add("%" + SqlText.escapeLike(leaseCode.trim()) + "%");
        }
        if (status != null && !status.trim().isEmpty()) {
            sb.append("AND b.status = ? ");
            params.add(status.trim());
        }

        try (PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to count billing records");
        }
    }

    @Override
    public void update(Connection conn, BillingPOJO b) {
        String sql = "UPDATE billing_records SET period_start = ?, period_end = ?, amount = ?, billing_date = ?, " +
                     "expected_amount = ?, updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(b.getPeriodStart()));
            ps.setDate(2, Date.valueOf(b.getPeriodEnd()));
            if (b.getAmount() != null) ps.setBigDecimal(3, b.getAmount()); else ps.setNull(3, java.sql.Types.NUMERIC);
            if (b.getBillingDate() != null) ps.setDate(4, Date.valueOf(b.getBillingDate())); else ps.setNull(4, java.sql.Types.DATE);
            if (b.getExpectedAmount() != null) ps.setBigDecimal(5, b.getExpectedAmount()); else ps.setNull(5, java.sql.Types.NUMERIC);
            if (b.getUpdatedBy() != null) ps.setLong(6, b.getUpdatedBy()); else ps.setNull(6, java.sql.Types.BIGINT);
            ps.setLong(7, b.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to update billing record");
        }
    }

    @Override
    public void updateStatus(Connection conn, Long id, String status, String cancelReason, Long updatedBy) {
        String sql = "UPDATE billing_records SET status = ?, cancellation_reason = ?, updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, cancelReason);
            if (updatedBy != null) ps.setLong(3, updatedBy); else ps.setNull(3, java.sql.Types.BIGINT);
            ps.setLong(4, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to update billing status");
        }
    }

    @Override
    public List<PendingBillingPOJO> listPending(Connection conn, int limit, int offset) {
        String sql = "SELECT * FROM v_pending_billing ORDER BY created_at DESC LIMIT ? OFFSET ?";
        List<PendingBillingPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PendingBillingPOJO p = new PendingBillingPOJO();
                    p.setId(rs.getLong("id"));
                    p.setCode(rs.getString("code"));
                    p.setLeaseId(rs.getLong("lease_id"));
                    p.setLeaseCode(rs.getString("lease_code"));
                    p.setCustomerId(rs.getLong("customer_id"));
                    p.setCustomerName(rs.getString("customer_name"));
                    Date psDate = rs.getDate("period_start");
                    if (psDate != null) p.setPeriodStart(psDate.toLocalDate());
                    Date peDate = rs.getDate("period_end");
                    if (peDate != null) p.setPeriodEnd(peDate.toLocalDate());
                    p.setAmount(rs.getBigDecimal("amount"));
                    Date bDate = rs.getDate("billing_date");
                    if (bDate != null) p.setBillingDate(bDate.toLocalDate());
                    p.setStatus(rs.getString("status"));
                    p.setExpectedAmount(rs.getBigDecimal("expected_amount"));
                    Timestamp cTs = rs.getTimestamp("created_at");
                    if (cTs != null) p.setCreatedAt(cTs.toLocalDateTime());
                    p.setDaysPending(rs.getInt("days_pending"));
                    p.setIncomplete(rs.getBoolean("is_incomplete"));
                    list.add(p);
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to list pending billing records");
        }
    }

    @Override
    public int countPending(Connection conn) {
        String sql = "SELECT count(*) FROM v_pending_billing";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
            return 0;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to count pending billing records");
        }
    }

    @Override
    public boolean hasBilling(Connection conn, Long leaseId) {
        String sql = "SELECT 1 FROM billing_records WHERE lease_id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, leaseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to check existing billing records");
        }
    }

    @Override
    public LocalDate lastPeriodEnd(Connection conn, Long leaseId) {
        String sql = "SELECT max(period_end) FROM billing_records WHERE lease_id = ? AND status <> 'Cancelled'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, leaseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Date d = rs.getDate(1);
                    if (d != null) return d.toLocalDate();
                }
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to check last billing period end");
        }
    }

    @Override
    public int countIncomplete(Connection conn, Long leaseId) {
        String sql = "SELECT count(*) FROM billing_records WHERE lease_id = ? AND status <> 'Cancelled' " +
                     "AND (status = 'Draft' OR amount IS NULL OR billing_date IS NULL)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, leaseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to count incomplete billing records");
        }
    }

    @Override
    public boolean findOverlap(Connection conn, Long leaseId, Long excludeBillingId, LocalDate start, LocalDate end) {
        String sql = "SELECT code FROM billing_records " +
                     "WHERE lease_id = ? AND status <> 'Cancelled' AND (id <> ? OR ? IS NULL) " +
                     "AND daterange(period_start, period_end, '[]') && daterange(?, ?, '[]') LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, leaseId);
            if (excludeBillingId != null) ps.setLong(2, excludeBillingId); else ps.setNull(2, java.sql.Types.BIGINT);
            if (excludeBillingId != null) ps.setLong(3, excludeBillingId); else ps.setNull(3, java.sql.Types.BIGINT);
            ps.setDate(4, Date.valueOf(start));
            ps.setDate(5, Date.valueOf(end));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to check billing overlap");
        }
    }

    private BillingPOJO mapRow(ResultSet rs) throws SQLException {
        BillingPOJO b = new BillingPOJO();
        b.setId(rs.getLong("id"));
        b.setCode(rs.getString("code"));
        b.setLeaseId(rs.getLong("lease_id"));
        b.setLeaseCode(rs.getString("lease_code"));
        b.setCustomerName(rs.getString("customer_name"));
        Date ps = rs.getDate("period_start");
        if (ps != null) b.setPeriodStart(ps.toLocalDate());
        Date pe = rs.getDate("period_end");
        if (pe != null) b.setPeriodEnd(pe.toLocalDate());
        b.setAmount(rs.getBigDecimal("amount"));
        Date bd = rs.getDate("billing_date");
        if (bd != null) b.setBillingDate(bd.toLocalDate());
        b.setStatus(rs.getString("status"));
        b.setExpectedAmount(rs.getBigDecimal("expected_amount"));
        b.setVariance(rs.getBigDecimal("variance"));
        b.setCancellationReason(rs.getString("cancellation_reason"));
        Timestamp cTs = rs.getTimestamp("created_at");
        if (cTs != null) b.setCreatedAt(cTs.toLocalDateTime());
        long cb = rs.getLong("created_by");
        if (!rs.wasNull()) b.setCreatedBy(cb);
        Timestamp uTs = rs.getTimestamp("updated_at");
        if (uTs != null) b.setUpdatedAt(uTs.toLocalDateTime());
        long ub = rs.getLong("updated_by");
        if (!rs.wasNull()) b.setUpdatedBy(ub);
        return b;
    }
}
