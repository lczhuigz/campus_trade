package com.campus.trade.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void hashShouldProduceSaltedPbkdf2Digest() {
        String first = PasswordUtil.hash("Abc12345");
        String second = PasswordUtil.hash("Abc12345");

        assertNotEquals(first, second, "同一密码两次加密必须使用不同盐值");
        assertTrue(first.startsWith("pbkdf2_sha256$120000$"));
        assertEquals(4, first.split("\\$").length);
        assertTrue(PasswordUtil.matches("Abc12345", first));
        assertTrue(PasswordUtil.matches("Abc12345", second));
    }

    @Test
    void matchesShouldRejectWrongPasswordAndBrokenHash() {
        String hash = PasswordUtil.hash("Abc12345");
        assertFalse(PasswordUtil.matches("Abc12346", hash));
        assertFalse(PasswordUtil.matches("", hash));
        assertFalse(PasswordUtil.matches("Abc12345", "plain-text"));
        assertFalse(PasswordUtil.matches(null, hash));
        assertFalse(PasswordUtil.matches("Abc12345", null));
    }

    @Test
    void randomCodeShouldBeSixDigits() {
        for (int i = 0; i < 20; i++) {
            String code = PasswordUtil.randomCode();
            assertEquals(6, code.length());
            assertTrue(code.matches("\\d{6}"));
        }
    }
}
