package com.aero.dao;

import com.aero.pojo.CustomerPOJO;
import java.sql.Connection;
import java.util.List;

public interface CustomerDAO {
    String insert(Connection conn, CustomerPOJO customer);
    CustomerPOJO findById(Connection conn, Long id);
    CustomerPOJO findByCode(Connection conn, String code);
    List<CustomerPOJO> search(Connection conn, String term, int limit, int offset);
    int countSearch(Connection conn, String term);
    void update(Connection conn, CustomerPOJO customer);
    void setStatus(Connection conn, Long id, String status, Long updatedBy);
    boolean hasOpenLease(Connection conn, Long customerId);
}
