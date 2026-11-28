package com.aero.test;

import com.aero.enums.Role;
import com.aero.service.AuthService;
import com.aero.util.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;

public abstract class TestBase {
    protected static final AuthService authService = new AuthService();

    @BeforeAll
    public static void initAll() {
        // Ensure clean session start
        Session.logout();
    }

    @AfterEach
    public void cleanupSession() {
        Session.logout();
    }

    protected void loginAsAdmin() {
        authService.login("anita.sharma@aero.demo", "Demo@1234");
    }

    protected void loginAsOperations() {
        authService.login("priya.nair@aero.demo", "Demo@1234");
    }

    protected void loginAsFinance() {
        authService.login("neha.kapoor@aero.demo", "Demo@1234");
    }

    protected void loginAsBusinessManager() {
        authService.login("sunita.desai@aero.demo", "Demo@1234");
    }
}
