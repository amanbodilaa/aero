package com.aero.util;

import com.aero.enums.Role;

public class Session {
    private static Long userId;
    private static String userName;
    private static String userEmail;
    private static Role role;

    public static synchronized void login(Long id, String name, String email, Role userRole) {
        userId = id;
        userName = name;
        userEmail = email;
        role = userRole;
    }

    public static synchronized void logout() {
        userId = null;
        userName = null;
        userEmail = null;
        role = null;
    }

    public static synchronized boolean isLoggedIn() {
        return userId != null;
    }

    public static synchronized Long getUserId() {
        return userId;
    }

    public static synchronized String getUserName() {
        return userName;
    }

    public static synchronized String getUserEmail() {
        return userEmail;
    }

    public static synchronized Role getRole() {
        return role;
    }
}
