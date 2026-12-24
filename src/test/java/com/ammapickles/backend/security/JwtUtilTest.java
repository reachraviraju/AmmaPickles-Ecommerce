package com.ammapickles.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    @Test
    void initFailsWhenSecretIsBlank() {
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "");
        ReflectionTestUtils.setField(jwtUtil, "expiration", 60000L);

        assertThrows(IllegalStateException.class, jwtUtil::init);
    }

    @Test
    void initFailsWhenSecretIsTooShort() {
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "too-short");
        ReflectionTestUtils.setField(jwtUtil, "expiration", 60000L);

        assertThrows(IllegalStateException.class, jwtUtil::init);
    }

    @Test
    void initSucceedsAndValidatesTokenWhenSecretIsStrongEnough() {
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "a-test-secret-that-is-clearly-longer-than-32-bytes");
        ReflectionTestUtils.setField(jwtUtil, "expiration", 60000L);
        jwtUtil.init();

        String token = jwtUtil.generateToken("user@example.com");
        assertEquals("user@example.com", jwtUtil.extractEmail(token));
        assertTrue(jwtUtil.validateToken(token, "user@example.com"));
        assertFalse(jwtUtil.validateToken(token, "other@example.com"));
    }
}
