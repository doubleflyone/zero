package com.example.inspection.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginAttemptServiceTest {

    @Test
    void locksUsernameAfterMaxFailures() {
        LoginAttemptService service = new LoginAttemptService();
        String username = "alice";

        for (int i = 0; i < 4; i++) {
            service.recordFailure(username, null);
            assertFalse(service.isLocked(username));
        }

        service.recordFailure(username, null);
        assertTrue(service.isLocked(username));
        assertTrue(service.getRemainingLockMinutes(username) > 0);
    }

    @Test
    void resetsCounterOnSuccess() {
        LoginAttemptService service = new LoginAttemptService();
        String username = "bob";

        for (int i = 0; i < 4; i++) service.recordFailure(username, null);
        assertFalse(service.isLocked(username));

        service.recordSuccess(username);

        for (int i = 0; i < 4; i++) service.recordFailure(username, null);
        assertFalse(service.isLocked(username));
    }

    @Test
    void blocksIpAfterMaxFailures() {
        LoginAttemptService service = new LoginAttemptService();
        String ip = "192.168.1.100";

        for (int i = 0; i < 19; i++) {
            service.recordFailure(null, ip);
            assertFalse(service.isIpBlocked(ip));
        }

        service.recordFailure(null, ip);
        assertTrue(service.isIpBlocked(ip));
    }

    @Test
    void usernameAndIpTrackedIndependently() {
        LoginAttemptService service = new LoginAttemptService();
        String username = "carol";
        String ip = "10.0.0.1";

        for (int i = 0; i < 5; i++) service.recordFailure(username, ip);

        assertTrue(service.isLocked(username));
        assertFalse(service.isIpBlocked(ip));
    }

    @Test
    void notLockedForUnknownUsername() {
        LoginAttemptService service = new LoginAttemptService();
        assertFalse(service.isLocked("nobody"));
        assertEquals(0, service.getRemainingLockMinutes("nobody"));
    }
}
