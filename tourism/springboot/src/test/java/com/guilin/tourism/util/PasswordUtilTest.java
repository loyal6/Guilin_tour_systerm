package com.guilin.tourism.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {
    @Test
    void createsAndVerifiesBcryptHash() {
        String hash = PasswordUtil.encode("course-password");
        assertTrue(hash.matches("^\\$2[ayb]\\$.*"));
        assertTrue(PasswordUtil.isSupportedHash(hash));
        assertTrue(PasswordUtil.matches("course-password", hash));
        assertFalse(PasswordUtil.matches("wrong-password", hash));
    }

    @Test
    void rejectsLegacyMd5Hashes() {
        String legacyMd5 = "15b29ffdce66e10527a65bc6d71ad94d";
        assertFalse(PasswordUtil.isSupportedHash(legacyMd5));
        assertFalse(PasswordUtil.matches("legacy-password", legacyMd5));
    }
}
