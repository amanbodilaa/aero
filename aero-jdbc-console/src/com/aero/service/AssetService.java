package com.aero.service;

import com.aero.dao.AssetDAO;
import com.aero.dao.impl.AssetDAOImpl;
import com.aero.enums.Permission;
import com.aero.exception.BusinessRuleException;
import com.aero.pojo.AssetPOJO;
import com.aero.util.JsonLite;
import com.aero.util.Session;
import com.aero.util.TransactionManager;

import java.time.LocalDate;
import java.util.List;

public class AssetService {
    private final AssetDAO assetDAO = new AssetDAOImpl();
    private final AuditService auditService = new AuditService();

    public String create(AssetPOJO asset) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.ASSET_CREATE);
            if (asset.getAcquisitionDate() != null && asset.getAcquisitionDate().isAfter(LocalDate.now())) {
                throw new BusinessRuleException("Acquisition date cannot be in the future.");
            }
            asset.setCreatedBy(Session.getUserId());
            asset.setUpdatedBy(Session.getUserId());

            String code = assetDAO.insert(conn, asset);

            auditService.record(conn, "Create", "Asset", asset.getId(), code, null,
                JsonLite.create().put("serial_number", asset.getSerialNumber()).put("status", asset.getStatus()).toJson(),
                "New asset created");
            return code;
        });
    }

    public List<AssetPOJO> search(String term, String assetType, String status, int limit, int offset) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.ASSET_VIEW);
            return assetDAO.search(conn, term, assetType, status, limit, offset);
        });
    }

    public int countSearch(String term, String assetType, String status) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.ASSET_VIEW);
            return assetDAO.countSearch(conn, term, assetType, status);
        });
    }

    public AssetPOJO findById(Long id) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.ASSET_VIEW);
            return assetDAO.findById(conn, id);
        });
    }

    public AssetPOJO findByCode(String code) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.ASSET_VIEW);
            return assetDAO.findByCode(conn, code);
        });
    }

    public List<AssetPOJO> listAvailable() {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.ASSET_VIEW);
            return assetDAO.listAvailable(conn);
        });
    }

    public void update(AssetPOJO asset) {
        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.ASSET_UPDATE);
            AssetPOJO old = assetDAO.findById(conn, asset.getId());
            if (old == null) {
                throw new BusinessRuleException("Asset not found.");
            }

            // Rule: serial locked once any lease exists
            boolean hasAnyLease = assetDAO.hasAnyLease(conn, asset.getId());
            if (hasAnyLease && !old.getSerialNumber().equals(asset.getSerialNumber())) {
                throw new BusinessRuleException("Serial number cannot be modified once a lease has been created for this asset.");
            }

            // Rule: While an open lease exists, cannot set to Available or Retired (only Under Maintenance is allowed)
            boolean hasOpenLease = assetDAO.hasOpenLease(conn, asset.getId());
            if (hasOpenLease) {
                if ("Available".equalsIgnoreCase(asset.getStatus()) || "Retired".equalsIgnoreCase(asset.getStatus())) {
                    throw new BusinessRuleException("Asset has an open lease and cannot be marked Available or Retired.");
                }
            }

            // Rule: Leased is never set by hand
            if ("Leased".equalsIgnoreCase(asset.getStatus()) && !"Leased".equalsIgnoreCase(old.getStatus())) {
                throw new BusinessRuleException("The 'Leased' status cannot be set manually; it is managed by lease activation.");
            }

            asset.setUpdatedBy(Session.getUserId());
            assetDAO.update(conn, asset);

            auditService.record(conn, "Update", "Asset", asset.getId(), old.getCode(),
                JsonLite.create().put("name", old.getName()).put("status", old.getStatus()).toJson(),
                JsonLite.create().put("name", asset.getName()).put("status", asset.getStatus()).toJson(),
                "Asset details updated");
        });
    }
}
