package com.aero.dao.impl;

import com.aero.dao.AssetDAO;
import com.aero.pojo.AssetPOJO;
import com.aero.util.SqlErrorHandler;
import com.aero.util.SqlText;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class AssetDAOImpl implements AssetDAO {

    @Override
    public String insert(Connection conn, AssetPOJO a) {
        String sql = "INSERT INTO assets (name, asset_type, serial_number, acquisition_date, status, created_by, updated_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id, code";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getName());
            ps.setString(2, a.getAssetType());
            ps.setString(3, a.getSerialNumber());
            ps.setDate(4, Date.valueOf(a.getAcquisitionDate()));
            ps.setString(5, a.getStatus() != null ? a.getStatus() : "Available");
            if (a.getCreatedBy() != null) ps.setLong(6, a.getCreatedBy()); else ps.setNull(6, java.sql.Types.BIGINT);
            if (a.getUpdatedBy() != null) ps.setLong(7, a.getUpdatedBy()); else ps.setNull(7, java.sql.Types.BIGINT);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    a.setId(rs.getLong("id"));
                    a.setCode(rs.getString("code"));
                    return a.getCode();
                }
            }
            throw new SQLException("Failed to return generated asset code");
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to create asset");
        }
    }

    @Override
    public AssetPOJO findById(Connection conn, Long id) {
        String sql = "SELECT id, code, name, asset_type, serial_number, acquisition_date, status, " +
                     "created_at, created_by, updated_at, updated_by FROM assets WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find asset by id");
        }
    }

    @Override
    public AssetPOJO findByCode(Connection conn, String code) {
        String sql = "SELECT id, code, name, asset_type, serial_number, acquisition_date, status, " +
                     "created_at, created_by, updated_at, updated_by FROM assets WHERE code = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find asset by code");
        }
    }

    @Override
    public AssetPOJO findBySerial(Connection conn, String serialNumber) {
        String sql = "SELECT id, code, name, asset_type, serial_number, acquisition_date, status, " +
                     "created_at, created_by, updated_at, updated_by FROM assets WHERE serial_number = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, serialNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find asset by serial number");
        }
    }

    @Override
    public List<AssetPOJO> search(Connection conn, String term, String assetType, String status, int limit, int offset) {
        StringBuilder sb = new StringBuilder("SELECT id, code, name, asset_type, serial_number, acquisition_date, status, ")
            .append("created_at, created_by, updated_at, updated_by FROM assets WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (term != null && !term.trim().isEmpty()) {
            sb.append("AND (name ILIKE ? ESCAPE '\\' OR code ILIKE ? ESCAPE '\\' OR serial_number ILIKE ? ESCAPE '\\') ");
            String p = "%" + SqlText.escapeLike(term.trim()) + "%";
            params.add(p); params.add(p); params.add(p);
        }
        if (assetType != null && !assetType.trim().isEmpty()) {
            sb.append("AND asset_type = ? ");
            params.add(assetType.trim());
        }
        if (status != null && !status.trim().isEmpty()) {
            sb.append("AND status = ? ");
            params.add(status.trim());
        }
        sb.append("ORDER BY code LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        List<AssetPOJO> list = new ArrayList<>();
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
            throw SqlErrorHandler.translate(e, "Failed to search assets");
        }
    }

    @Override
    public int countSearch(Connection conn, String term, String assetType, String status) {
        StringBuilder sb = new StringBuilder("SELECT count(*) FROM assets WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (term != null && !term.trim().isEmpty()) {
            sb.append("AND (name ILIKE ? ESCAPE '\\' OR code ILIKE ? ESCAPE '\\' OR serial_number ILIKE ? ESCAPE '\\') ");
            String p = "%" + SqlText.escapeLike(term.trim()) + "%";
            params.add(p); params.add(p); params.add(p);
        }
        if (assetType != null && !assetType.trim().isEmpty()) {
            sb.append("AND asset_type = ? ");
            params.add(assetType.trim());
        }
        if (status != null && !status.trim().isEmpty()) {
            sb.append("AND status = ? ");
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
            throw SqlErrorHandler.translate(e, "Failed to count assets");
        }
    }

    @Override
    public void update(Connection conn, AssetPOJO a) {
        String sql = "UPDATE assets SET name = ?, asset_type = ?, serial_number = ?, acquisition_date = ?, status = ?, updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getName());
            ps.setString(2, a.getAssetType());
            ps.setString(3, a.getSerialNumber());
            ps.setDate(4, Date.valueOf(a.getAcquisitionDate()));
            ps.setString(5, a.getStatus());
            if (a.getUpdatedBy() != null) ps.setLong(6, a.getUpdatedBy()); else ps.setNull(6, java.sql.Types.BIGINT);
            ps.setLong(7, a.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to update asset");
        }
    }

    @Override
    public void setStatus(Connection conn, Long id, String status, Long updatedBy) {
        String sql = "UPDATE assets SET status = ?, updated_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            if (updatedBy != null) ps.setLong(2, updatedBy); else ps.setNull(2, java.sql.Types.BIGINT);
            ps.setLong(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to update asset status");
        }
    }

    @Override
    public boolean hasAnyLease(Connection conn, Long assetId) {
        String sql = "SELECT 1 FROM leases WHERE asset_id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, assetId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to check if asset has leases");
        }
    }

    @Override
    public boolean hasOpenLease(Connection conn, Long assetId) {
        String sql = "SELECT 1 FROM leases WHERE asset_id = ? AND status <> 'Closed' LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, assetId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to check if asset has open leases");
        }
    }

    @Override
    public List<AssetPOJO> listAvailable(Connection conn) {
        String sql = "SELECT id, code, name, asset_type, serial_number, acquisition_date, status, " +
                     "created_at, created_by, updated_at, updated_by FROM assets WHERE status = 'Available' ORDER BY code";
        List<AssetPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to list available assets");
        }
    }

    private AssetPOJO mapRow(ResultSet rs) throws SQLException {
        AssetPOJO a = new AssetPOJO();
        a.setId(rs.getLong("id"));
        a.setCode(rs.getString("code"));
        a.setName(rs.getString("name"));
        a.setAssetType(rs.getString("asset_type"));
        a.setSerialNumber(rs.getString("serial_number"));
        Date d = rs.getDate("acquisition_date");
        if (d != null) a.setAcquisitionDate(d.toLocalDate());
        a.setStatus(rs.getString("status"));
        Timestamp cTs = rs.getTimestamp("created_at");
        if (cTs != null) a.setCreatedAt(cTs.toLocalDateTime());
        long cb = rs.getLong("created_by");
        if (!rs.wasNull()) a.setCreatedBy(cb);
        Timestamp uTs = rs.getTimestamp("updated_at");
        if (uTs != null) a.setUpdatedAt(uTs.toLocalDateTime());
        long ub = rs.getLong("updated_by");
        if (!rs.wasNull()) a.setUpdatedBy(ub);
        return a;
    }
}
