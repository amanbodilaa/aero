package com.aero.dao.impl;

import com.aero.dao.LeaseDAO;
import com.aero.pojo.LeaseOverviewPOJO;
import com.aero.pojo.LeasePOJO;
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

public class LeaseDAOImpl implements LeaseDAO {

    @Override
    public String insert(Connection conn, LeasePOJO l) {
        String sql = "INSERT INTO leases (customer_id, asset_id, start_date, end_date, currency, status, owner_user_id, created_by, updated_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id, code";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, l.getCustomerId());
            ps.setLong(2, l.getAssetId());
            ps.setDate(3, Date.valueOf(l.getStartDate()));
            ps.setDate(4, Date.valueOf(l.getEndDate()));
            ps.setString(5, l.getCurrency() != null ? l.getCurrency() : "USD");
            ps.setString(6, l.getStatus() != null ? l.getStatus() : "Draft");
            ps.setLong(7, l.getOwnerUserId());
            if (l.getCreatedBy() != null) ps.setLong(8, l.getCreatedBy()); else ps.setNull(8, java.sql.Types.BIGINT);
            if (l.getUpdatedBy() != null) ps.setLong(9, l.getUpdatedBy()); else ps.setNull(9, java.sql.Types.BIGINT);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    l.setId(rs.getLong("id"));
                    l.setCode(rs.getString("code"));
                    return l.getCode();
                }
            }
            throw new SQLException("Failed to return generated lease code");
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to create lease");
        }
    }

    @Override
    public LeasePOJO findById(Connection conn, Long id) {
        String sql = "SELECT l.id, l.code, l.customer_id, c.name as customer_name, l.asset_id, a.name as asset_name, " +
                     "l.start_date, l.end_date, l.currency, l.status, l.owner_user_id, u.name as owner_name, " +
                     "l.actual_return_date, l.return_condition, l.closed_at, l.closed_by, " +
                     "l.created_at, l.created_by, l.updated_at, l.updated_by " +
                     "FROM leases l " +
                     "JOIN customers c ON c.id = l.customer_id " +
                     "JOIN assets a ON a.id = l.asset_id " +
                     "JOIN users u ON u.id = l.owner_user_id " +
                     "WHERE l.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find lease by id");
        }
    }

    @Override
    public LeasePOJO findByCode(Connection conn, String code) {
        String sql = "SELECT l.id, l.code, l.customer_id, c.name as customer_name, l.asset_id, a.name as asset_name, " +
                     "l.start_date, l.end_date, l.currency, l.status, l.owner_user_id, u.name as owner_name, " +
                     "l.actual_return_date, l.return_condition, l.closed_at, l.closed_by, " +
                     "l.created_at, l.created_by, l.updated_at, l.updated_by " +
                     "FROM leases l " +
                     "JOIN customers c ON c.id = l.customer_id " +
                     "JOIN assets a ON a.id = l.asset_id " +
                     "JOIN users u ON u.id = l.owner_user_id " +
                     "WHERE l.code = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find lease by code");
        }
    }

    @Override
    public List<LeaseOverviewPOJO> search(Connection conn, String code, String customer, String asset, String status, LocalDate fromDate, LocalDate toDate, int limit, int offset) {
        StringBuilder sb = new StringBuilder("SELECT * FROM v_lease_overview WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (code != null && !code.trim().isEmpty()) {
            sb.append("AND code ILIKE ? ESCAPE '\\' ");
            params.add("%" + SqlText.escapeLike(code.trim()) + "%");
        }
        if (customer != null && !customer.trim().isEmpty()) {
            sb.append("AND (customer_name ILIKE ? ESCAPE '\\' OR customer_code ILIKE ? ESCAPE '\\') ");
            String p = "%" + SqlText.escapeLike(customer.trim()) + "%";
            params.add(p); params.add(p);
        }
        if (asset != null && !asset.trim().isEmpty()) {
            sb.append("AND (asset_name ILIKE ? ESCAPE '\\' OR asset_code ILIKE ? ESCAPE '\\') ");
            String p = "%" + SqlText.escapeLike(asset.trim()) + "%";
            params.add(p); params.add(p);
        }
        if (status != null && !status.trim().isEmpty()) {
            sb.append("AND status = ? ");
            params.add(status.trim());
        }
        if (fromDate != null) {
            sb.append("AND start_date >= ? ");
            params.add(Date.valueOf(fromDate));
        }
        if (toDate != null) {
            sb.append("AND end_date <= ? ");
            params.add(Date.valueOf(toDate));
        }
        sb.append("ORDER BY code LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        List<LeaseOverviewPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapOverviewRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to search leases");
        }
    }

    @Override
    public int countSearch(Connection conn, String code, String customer, String asset, String status, LocalDate fromDate, LocalDate toDate) {
        StringBuilder sb = new StringBuilder("SELECT count(*) FROM v_lease_overview WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (code != null && !code.trim().isEmpty()) {
            sb.append("AND code ILIKE ? ESCAPE '\\' ");
            params.add("%" + SqlText.escapeLike(code.trim()) + "%");
        }
        if (customer != null && !customer.trim().isEmpty()) {
            sb.append("AND (customer_name ILIKE ? ESCAPE '\\' OR customer_code ILIKE ? ESCAPE '\\') ");
            String p = "%" + SqlText.escapeLike(customer.trim()) + "%";
            params.add(p); params.add(p);
        }
        if (asset != null && !asset.trim().isEmpty()) {
            sb.append("AND (asset_name ILIKE ? ESCAPE '\\' OR asset_code ILIKE ? ESCAPE '\\') ");
            String p = "%" + SqlText.escapeLike(asset.trim()) + "%";
            params.add(p); params.add(p);
        }
        if (status != null && !status.trim().isEmpty()) {
            sb.append("AND status = ? ");
            params.add(status.trim());
        }
        if (fromDate != null) {
            sb.append("AND start_date >= ? ");
            params.add(Date.valueOf(fromDate));
        }
        if (toDate != null) {
            sb.append("AND end_date <= ? ");
            params.add(Date.valueOf(toDate));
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
            throw SqlErrorHandler.translate(e, "Failed to count leases");
        }
    }

    @Override
    public void update(Connection conn, LeasePOJO l) {
        String sql = "UPDATE leases SET customer_id = ?, asset_id = ?, start_date = ?, end_date = ?, updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, l.getCustomerId());
            ps.setLong(2, l.getAssetId());
            ps.setDate(3, Date.valueOf(l.getStartDate()));
            ps.setDate(4, Date.valueOf(l.getEndDate()));
            if (l.getUpdatedBy() != null) ps.setLong(5, l.getUpdatedBy()); else ps.setNull(5, java.sql.Types.BIGINT);
            ps.setLong(6, l.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to update lease");
        }
    }

    @Override
    public void close(Connection conn, Long leaseId, LocalDate actualReturnDate, String returnCondition, Long closedBy) {
        String sql = "UPDATE leases SET status = 'Closed', actual_return_date = ?, return_condition = ?, " +
                     "closed_at = now(), closed_by = ?, updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(actualReturnDate));
            ps.setString(2, returnCondition);
            ps.setLong(3, closedBy);
            ps.setLong(4, closedBy);
            ps.setLong(5, leaseId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to close lease");
        }
    }

    @Override
    public boolean findOverlap(Connection conn, Long assetId, Long excludeLeaseId, LocalDate start, LocalDate end) {
        String sql = "SELECT code FROM leases " +
                     "WHERE asset_id = ? AND status <> 'Closed' AND (id <> ? OR ? IS NULL) " +
                     "AND daterange(start_date, end_date, '[]') && daterange(?, ?, '[]') LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, assetId);
            if (excludeLeaseId != null) ps.setLong(2, excludeLeaseId); else ps.setNull(2, java.sql.Types.BIGINT);
            if (excludeLeaseId != null) ps.setLong(3, excludeLeaseId); else ps.setNull(3, java.sql.Types.BIGINT);
            ps.setDate(4, Date.valueOf(start));
            ps.setDate(5, Date.valueOf(end));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to check lease date overlap");
        }
    }

    @Override
    public List<LeaseOverviewPOJO> listOverdue(Connection conn, int limit, int offset) {
        String sql = "SELECT * FROM v_overdue_leases LIMIT ? OFFSET ?";
        List<LeaseOverviewPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapOverviewRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to list overdue leases");
        }
    }

    @Override
    public int countOverdue(Connection conn) {
        String sql = "SELECT count(*) FROM v_overdue_leases";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
            return 0;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to count overdue leases");
        }
    }

    private LeasePOJO mapRow(ResultSet rs) throws SQLException {
        LeasePOJO l = new LeasePOJO();
        l.setId(rs.getLong("id"));
        l.setCode(rs.getString("code"));
        l.setCustomerId(rs.getLong("customer_id"));
        l.setCustomerName(rs.getString("customer_name"));
        l.setAssetId(rs.getLong("asset_id"));
        l.setAssetName(rs.getString("asset_name"));
        Date s = rs.getDate("start_date");
        if (s != null) l.setStartDate(s.toLocalDate());
        Date e = rs.getDate("end_date");
        if (e != null) l.setEndDate(e.toLocalDate());
        l.setCurrency(rs.getString("currency"));
        l.setStatus(rs.getString("status"));
        l.setOwnerUserId(rs.getLong("owner_user_id"));
        l.setOwnerName(rs.getString("owner_name"));
        Date r = rs.getDate("actual_return_date");
        if (r != null) l.setActualReturnDate(r.toLocalDate());
        l.setReturnCondition(rs.getString("return_condition"));
        Timestamp cls = rs.getTimestamp("closed_at");
        if (cls != null) l.setClosedAt(cls.toLocalDateTime());
        long clb = rs.getLong("closed_by");
        if (!rs.wasNull()) l.setClosedBy(clb);
        Timestamp cTs = rs.getTimestamp("created_at");
        if (cTs != null) l.setCreatedAt(cTs.toLocalDateTime());
        long cb = rs.getLong("created_by");
        if (!rs.wasNull()) l.setCreatedBy(cb);
        Timestamp uTs = rs.getTimestamp("updated_at");
        if (uTs != null) l.setUpdatedAt(uTs.toLocalDateTime());
        long ub = rs.getLong("updated_by");
        if (!rs.wasNull()) l.setUpdatedBy(ub);
        return l;
    }

    private LeaseOverviewPOJO mapOverviewRow(ResultSet rs) throws SQLException {
        LeaseOverviewPOJO o = new LeaseOverviewPOJO();
        o.setId(rs.getLong("id"));
        o.setCode(rs.getString("code"));
        o.setStatus(rs.getString("status"));
        Date s = rs.getDate("start_date");
        if (s != null) o.setStartDate(s.toLocalDate());
        Date e = rs.getDate("end_date");
        if (e != null) o.setEndDate(e.toLocalDate());
        o.setCurrency(rs.getString("currency"));
        o.setDurationDays(rs.getInt("duration_days"));
        o.setCustomerId(rs.getLong("customer_id"));
        o.setCustomerCode(rs.getString("customer_code"));
        o.setCustomerName(rs.getString("customer_name"));
        o.setAssetId(rs.getLong("asset_id"));
        o.setAssetCode(rs.getString("asset_code"));
        o.setAssetName(rs.getString("asset_name"));
        o.setAssetType(rs.getString("asset_type"));
        o.setOwnerName(rs.getString("owner_name"));
        Date ret = rs.getDate("actual_return_date");
        if (ret != null) o.setActualReturnDate(ret.toLocalDate());
        o.setReturnCondition(rs.getString("return_condition"));
        Timestamp cl = rs.getTimestamp("closed_at");
        if (cl != null) o.setClosedAt(cl.toLocalDateTime());
        o.setOverdue(rs.getBoolean("is_overdue"));
        o.setDaysOverdue(rs.getInt("days_overdue"));
        return o;
    }
}
