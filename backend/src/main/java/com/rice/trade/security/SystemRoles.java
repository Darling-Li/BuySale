package com.rice.trade.security;

public final class SystemRoles {

    public static final String SUPER_ADMIN = "SUPER_ADMIN";
    public static final String ADMIN = "ADMIN";
    public static final String USER = "USER";
    public static final String SUPER_ADMIN_USERNAME = "superAdmin";

    public static final String ROLE_SUPER_ADMIN = "ROLE_" + SUPER_ADMIN;
    public static final String ROLE_ADMIN = "ROLE_" + ADMIN;

    private SystemRoles() {
    }

    public static boolean isSuperAdminUsername(String username) {
        return SUPER_ADMIN_USERNAME.equalsIgnoreCase(username);
    }
}
