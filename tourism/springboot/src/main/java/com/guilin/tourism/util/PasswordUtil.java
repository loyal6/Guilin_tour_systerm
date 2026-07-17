package com.guilin.tourism.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public final class PasswordUtil {
    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();
    private static final String BCRYPT_PATTERN = "^\\$2[ayb]\\$\\d{2}\\$[./A-Za-z0-9]{53}$";

    private PasswordUtil() {}

    public static String encode(String rawPassword) {
        if (rawPassword == null) throw new IllegalArgumentException("密码不能为空");
        return BCRYPT.encode(rawPassword);
    }

    public static boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) return false;
        return isSupportedHash(storedHash) && BCRYPT.matches(rawPassword, storedHash);
    }

    public static boolean isSupportedHash(String value) {
        return value != null && value.matches(BCRYPT_PATTERN);
    }
}
