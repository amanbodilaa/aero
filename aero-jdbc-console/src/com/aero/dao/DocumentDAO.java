package com.aero.dao;

import com.aero.pojo.LeaseDocumentPOJO;
import java.sql.Connection;
import java.util.List;

public interface DocumentDAO {
    String insert(Connection conn, LeaseDocumentPOJO doc);
    List<LeaseDocumentPOJO> listByLease(Connection conn, Long leaseId);
    LeaseDocumentPOJO findById(Connection conn, Long id);
    int nextVersion(Connection conn, Long leaseId, String fileName);
}
