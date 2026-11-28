package com.aero.dao.impl;

import com.aero.dao.ChargeDAO;
import com.aero.pojo.LeaseChargePOJO;
import com.aero.util.SqlErrorHandler;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ChargeDAOImpl implements ChargeDAO {

    @Override
    public String insert(Connection conn, LeaseChargePOJO c) {
        String sql = "INSERT INTO lease_charges (lease_id, charge_type, rate, frequency, effective_date, created_by, updated_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id, code";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, c.getLeaseId());
            ps.setString(2, c.getChargeType());
            ps.setBigDecimal(3, c.getRate());
            ps.setString(4, c.getFrequency());
            ps.setDate(5, Date.valueOf(c.getEffectiveDate()));
            if (c.getCreatedBy() != null) ps.setLong(6, c.getCreatedBy()); else ps.setNull(6, java.sql.Types.BIGINT);
            if (c.getUpdatedBy() != null) ps.setLong(7, c.getUpdatedBy()); else ps.setNull(7, java.sql.Types.BIGINT);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    c.setId(rs.getLong("id"));
                    c.setCode(rs.getString("code"));
                    return c.getCode();
                }
            }
            throw new SQLException("Failed to return generated charge code");
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to create lease charge");
        }
    }

    @Override
    public void update(Connection conn, LeaseChargePOJO c) {
        String sql = "UPDATE lease_charges SET rate = ?, frequency = ?, effective_date = ?, updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, c.getRate());
            ps.setString(2, c.getFrequency());
            ps.setDate(3, Date.valueOf(c.getEffectiveDate()));
            if (c.getUpdatedBy() != null) ps.setLong(4, c.getUpdatedBy()); else ps.setNull(4, java.sql.Types.BIGINT);
            ps.setLong(5, c.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to update lease charge");
        }
    }

    @Override
    public List<LeaseChargePOJO> listByLease(Connection conn, Long leaseId) {
        String sql = "SELECT id, code, lease_id, charge_type, rate, frequency, effective_date, " +
                     "created_at, created_by, updated_at, updated_by FROM lease_charges WHERE lease_id = ? ORDER BY id";
        List<LeaseChargePOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, leaseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to list lease charges");
        }
    }

    @Override
    public LeaseChargePOJO findByLeaseAndType(Connection conn, Long leaseId, String chargeType) {
        String sql = "SELECT id, code, lease_id, charge_type, rate, frequency, effective_date, " +
                     "created_at, created_by, updated_at, updated_by FROM lease_charges WHERE lease_id = ? AND charge_type = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, leaseId);
            ps.setString(2, chargeType);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find charge by type");
        }
    }

    @Override
    public BigDecimal expectedAmount(Connection conn, Long leaseId, LocalDate start, LocalDate end) {
        String sql = "SELECT fn_expected_billing(?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, leaseId);
            ps.setDate(2, Date.valueOf(start));
            ps.setDate(3, Date.valueOf(end));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal val = rs.getBigDecimal(1);
                    return val != null ? val : BigDecimal.ZERO;
                }
            }
            return BigDecimal.ZERO;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to calculate expected billing amount");
        }
    }

    private LeaseChargePOJO mapRow(ResultSet rs) throws SQLException {
        LeaseChargePOJO c = new LeaseChargePOJO();
        c.setId(rs.getLong("id"));
        c.setCode(rs.getString("code"));
        c.setLeaseId(rs.getLong("lease_id"));
        c.setChargeType(rs.getString("charge_type"));
        c.setRate(rs.getBigDecimal("rate"));
        c.setFrequency(rs.getString("frequency"));
        Date ed = rs.getDate("effective_date");
        if (ed != null) c.setEffectiveDate(ed.toLocalDate());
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
