package com.aero.service;

import com.aero.dao.RoleDAO;
import com.aero.dao.SettingsDAO;
import com.aero.dao.UserDAO;
import com.aero.dao.impl.RoleDAOImpl;
import com.aero.dao.impl.SettingsDAOImpl;
import com.aero.dao.impl.UserDAOImpl;
import com.aero.enums.Permission;
import com.aero.enums.Role;
import com.aero.exception.BusinessRuleException;
import com.aero.pojo.RolePOJO;
import com.aero.pojo.UserPOJO;
import com.aero.util.JsonLite;
import com.aero.util.Session;
import com.aero.util.TransactionManager;

import java.util.List;

public class UserService {
    private final UserDAO userDAO = new UserDAOImpl();
    private final RoleDAO roleDAO = new RoleDAOImpl();
    private final SettingsDAO settingsDAO = new SettingsDAOImpl();
    private final AuditService auditService = new AuditService();

    public int getMinPasswordLength() {
        return TransactionManager.run(conn -> settingsDAO.getInt(conn, "password_min_length", 8));
    }

    public List<RolePOJO> getRoles() {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.USER_CREATE);
            return roleDAO.list(conn);
        });
    }

    public Long create(UserPOJO user, String plainPassword) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.USER_CREATE);
            user.setCreatedBy(Session.getUserId());
            user.setUpdatedBy(Session.getUserId());

            Long id = userDAO.insert(conn, user, plainPassword);

            auditService.record(conn, "Create", "User", id, null, null,
                JsonLite.create().put("email", user.getEmail()).put("role_id", user.getRoleId()).toJson(), "New user created");
            return id;
        });
    }

    public List<UserPOJO> search(String term, int limit, int offset) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.USER_CREATE);
            return userDAO.search(conn, term, limit, offset);
        });
    }

    public int countSearch(String term) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.USER_CREATE);
            return userDAO.countSearch(conn, term);
        });
    }

    public UserPOJO findById(Long id) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.USER_CREATE);
            return userDAO.findById(conn, id);
        });
    }

    public void update(UserPOJO user) {
        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.USER_UPDATE);
            UserPOJO old = userDAO.findById(conn, user.getId());
            if (old == null) {
                throw new BusinessRuleException("User not found.");
            }

            user.setUpdatedBy(Session.getUserId());
            userDAO.update(conn, user);

            boolean roleChanged = !old.getRoleId().equals(user.getRoleId());
            String action = roleChanged ? "Role Change" : "Update";

            auditService.record(conn, action, "User", user.getId(), null,
                JsonLite.create().put("name", old.getName()).put("role_id", old.getRoleId()).toJson(),
                JsonLite.create().put("name", user.getName()).put("role_id", user.getRoleId()).toJson(),
                roleChanged ? "User role modified" : "User details updated");
        });
    }

    public void deactivate(Long userId, String reason) {
        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.USER_DEACTIVATE);
            if (userId.equals(Session.getUserId())) {
                throw new BusinessRuleException("You cannot deactivate your own account.");
            }
            UserPOJO old = userDAO.findById(conn, userId);
            if (old == null) {
                throw new BusinessRuleException("User not found.");
            }

            userDAO.setStatus(conn, userId, "Inactive", Session.getUserId());

            auditService.record(conn, "Deactivate", "User", userId, null,
                JsonLite.create().put("status", old.getStatus()).toJson(),
                JsonLite.create().put("status", "Inactive").toJson(),
                reason != null ? reason : "User deactivated");
        });
    }
}
