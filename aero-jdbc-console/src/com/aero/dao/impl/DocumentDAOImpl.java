package com.aero.dao.impl;

import com.aero.dao.DocumentDAO;
import com.aero.pojo.LeaseDocumentPOJO;
import com.aero.util.SqlErrorHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class DocumentDAOImpl implements DocumentDAO {

    @Override
    public String insert(Connection conn, LeaseDocumentPOJO d) {
        String sql = "INSERT INTO lease_documents (lease_id, file_name, document_type, version_no, mime_type, size_bytes, storage_key, checksum, uploaded_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id, code";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, d.getLeaseId());
            ps.setString(2, d.getFileName());
            ps.setString(3, d.getDocumentType());
            ps.setInt(4, d.getVersionNo());
            ps.setString(5, d.getMimeType());
            ps.setLong(6, d.getSizeBytes());
            ps.setString(7, d.getStorageKey());
            ps.setString(8, d.getChecksum());
            ps.setLong(9, d.getUploadedBy());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    d.setId(rs.getLong("id"));
                    d.setCode(rs.getString("code"));
                    return d.getCode();
                }
            }
            throw new SQLException("Failed to return generated document code");
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to insert lease document");
        }
    }

    @Override
    public List<LeaseDocumentPOJO> listByLease(Connection conn, Long leaseId) {
        String sql = "SELECT d.id, d.code, d.lease_id, d.file_name, d.document_type, d.version_no, " +
                     "d.mime_type, d.size_bytes, d.storage_key, d.checksum, d.uploaded_by, u.name as uploader_name, d.uploaded_at " +
                     "FROM lease_documents d JOIN users u ON u.id = d.uploaded_by " +
                     "WHERE d.lease_id = ? ORDER BY d.file_name, d.version_no DESC";
        List<LeaseDocumentPOJO> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, leaseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to list lease documents");
        }
    }

    @Override
    public LeaseDocumentPOJO findById(Connection conn, Long id) {
        String sql = "SELECT d.id, d.code, d.lease_id, d.file_name, d.document_type, d.version_no, " +
                     "d.mime_type, d.size_bytes, d.storage_key, d.checksum, d.uploaded_by, u.name as uploader_name, d.uploaded_at " +
                     "FROM lease_documents d JOIN users u ON u.id = d.uploaded_by " +
                     "WHERE d.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to find document by id");
        }
    }

    @Override
    public int nextVersion(Connection conn, Long leaseId, String fileName) {
        String sql = "SELECT coalesce(max(version_no), 0) + 1 FROM lease_documents WHERE lease_id = ? AND file_name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, leaseId);
            ps.setString(2, fileName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
            return 1;
        } catch (SQLException e) {
            throw SqlErrorHandler.translate(e, "Failed to determine next document version");
        }
    }

    private LeaseDocumentPOJO mapRow(ResultSet rs) throws SQLException {
        LeaseDocumentPOJO d = new LeaseDocumentPOJO();
        d.setId(rs.getLong("id"));
        d.setCode(rs.getString("code"));
        d.setLeaseId(rs.getLong("lease_id"));
        d.setFileName(rs.getString("file_name"));
        d.setDocumentType(rs.getString("document_type"));
        d.setVersionNo(rs.getInt("version_no"));
        d.setMimeType(rs.getString("mime_type"));
        d.setSizeBytes(rs.getLong("size_bytes"));
        d.setStorageKey(rs.getString("storage_key"));
        d.setChecksum(rs.getString("checksum"));
        d.setUploadedBy(rs.getLong("uploaded_by"));
        d.setUploaderName(rs.getString("uploader_name"));
        Timestamp ts = rs.getTimestamp("uploaded_at");
        if (ts != null) d.setUploadedAt(ts.toLocalDateTime());
        return d;
    }
}
