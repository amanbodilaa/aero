package com.aero.test;

import com.aero.exception.BusinessRuleException;
import com.aero.pojo.UserPOJO;
import com.aero.service.UserService;
import com.aero.util.Session;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class UserServiceTest extends TestBase {
    private final UserService userService = new UserService();

    @Test
    @DisplayName("Case 3: Admin cannot deactivate their own account")
    public void testAdminSelfDeactivationRefused() {
        loginAsAdmin();
        Long adminId = Session.getUserId();

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> {
            userService.deactivate(adminId, "Attempting self-deactivation");
        });
        assertTrue(ex.getMessage().contains("cannot deactivate your own account"));
    }

    @Test
    @DisplayName("Search users returns populated list")
    public void testSearchUsers() {
        loginAsAdmin();
        List<UserPOJO> list = userService.search("sharma", 10, 0);
        assertNotNull(list);
        assertFalse(list.isEmpty());
        assertTrue(list.stream().anyMatch(u -> u.getEmail().contains("anita.sharma@aero.demo")));
    }

    @Test
    @DisplayName("Create user with unique email succeeds")
    public void testCreateUser() {
        loginAsAdmin();
        UserPOJO u = new UserPOJO();
        String uniqueEmail = "junit.test." + System.currentTimeMillis() + "@aero.demo";
        u.setName("JUnit Test User");
        u.setEmail(uniqueEmail);
        u.setRoleId((short) 2); // Operations
        u.setStatus("Active");

        Long id = userService.create(u, "TestPass@1234");
        assertNotNull(id);
        assertTrue(id > 0);

        UserPOJO fetched = userService.findById(id);
        assertNotNull(fetched);
        assertEquals(uniqueEmail, fetched.getEmail());
    }
}
