package com.example.inspection.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtUtilTest {
    private final JwtUtil jwtUtil = new JwtUtil("test-secret-that-is-at-least-32-bytes-long", 60_000);

    @Test
    void generatesAndValidatesToken() {
        String token = jwtUtil.generateToken("admin", "admin");

        assertTrue(jwtUtil.validateToken(token));
        assertEquals("admin", jwtUtil.getUsernameFromToken(token));
        assertEquals("admin", jwtUtil.getRoleFromToken(token));
    }

    @Test
    void rejectsMalformedToken() {
        assertFalse(jwtUtil.validateToken("not-a-token"));
    }
}
