package com.aero.service;

import com.aero.dao.CustomerDAO;
import com.aero.dao.impl.CustomerDAOImpl;
import com.aero.enums.Permission;
import com.aero.exception.BusinessRuleException;
import com.aero.pojo.CustomerPOJO;
import com.aero.util.JsonLite;
import com.aero.util.Session;
import com.aero.util.TransactionManager;

import java.util.List;

public class CustomerService {
    private final CustomerDAO customerDAO = new CustomerDAOImpl();
    private final AuditService auditService = new AuditService();

    public String create(CustomerPOJO customer) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.CUSTOMER_CREATE);
            customer.setCreatedBy(Session.getUserId());
            customer.setUpdatedBy(Session.getUserId());

            String code = customerDAO.insert(conn, customer);

            auditService.record(conn, "Create", "Customer", customer.getId(), code, null,
                JsonLite.create().put("name", customer.getName()).put("email", customer.getEmail()).toJson(),
                "New customer created");
            return code;
        });
    }

    public List<CustomerPOJO> search(String term, int limit, int offset) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.CUSTOMER_VIEW);
            return customerDAO.search(conn, term, limit, offset);
        });
    }

    public int countSearch(String term) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.CUSTOMER_VIEW);
            return customerDAO.countSearch(conn, term);
        });
    }

    public CustomerPOJO findById(Long id) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.CUSTOMER_VIEW);
            return customerDAO.findById(conn, id);
        });
    }

    public CustomerPOJO findByCode(String code) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.CUSTOMER_VIEW);
            return customerDAO.findByCode(conn, code);
        });
    }

    public void update(CustomerPOJO customer) {
        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.CUSTOMER_UPDATE);
            CustomerPOJO old = customerDAO.findById(conn, customer.getId());
            if (old == null) {
                throw new BusinessRuleException("Customer not found.");
            }

            customer.setUpdatedBy(Session.getUserId());
            customerDAO.update(conn, customer);

            auditService.record(conn, "Update", "Customer", customer.getId(), old.getCode(),
                JsonLite.create().put("name", old.getName()).put("contact_person", old.getContactPerson()).put("phone", old.getPhone()).toJson(),
                JsonLite.create().put("name", customer.getName()).put("contact_person", customer.getContactPerson()).put("phone", customer.getPhone()).toJson(),
                "Customer details updated");
        });
    }

    public void deactivate(Long customerId, String reason) {
        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.CUSTOMER_DEACTIVATE);
            CustomerPOJO old = customerDAO.findById(conn, customerId);
            if (old == null) {
                throw new BusinessRuleException("Customer not found.");
            }

            if (customerDAO.hasOpenLease(conn, customerId)) {
                throw new BusinessRuleException("Customer has an open lease and cannot be deactivated.");
            }

            customerDAO.setStatus(conn, customerId, "Inactive", Session.getUserId());

            auditService.record(conn, "Deactivate", "Customer", customerId, old.getCode(),
                JsonLite.create().put("status", old.getStatus()).toJson(),
                JsonLite.create().put("status", "Inactive").toJson(),
                reason != null ? reason : "Customer deactivated");
        });
    }
}
