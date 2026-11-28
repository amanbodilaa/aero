package com.aero.dao;

import com.aero.pojo.AssetPOJO;
import java.sql.Connection;
import java.util.List;

public interface AssetDAO {
    String insert(Connection conn, AssetPOJO asset);
    AssetPOJO findById(Connection conn, Long id);
    AssetPOJO findByCode(Connection conn, String code);
    AssetPOJO findBySerial(Connection conn, String serialNumber);
    List<AssetPOJO> search(Connection conn, String term, String assetType, String status, int limit, int offset);
    int countSearch(Connection conn, String term, String assetType, String status);
    void update(Connection conn, AssetPOJO asset);
    void setStatus(Connection conn, Long id, String status, Long updatedBy);
    boolean hasAnyLease(Connection conn, Long assetId);
    boolean hasOpenLease(Connection conn, Long assetId);
    List<AssetPOJO> listAvailable(Connection conn);
}
