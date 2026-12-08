package com.example.inspection.service;

import com.example.inspection.mapper.UserMapper;
import com.example.inspection.model.User;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserAuthCacheTest {
    @Test
    void reusesCachedUserAndReloadsAfterInvalidation() {
        UserMapper mapper = mock(UserMapper.class);
        User user = new User();
        user.setUsername("admin");
        user.setRole("admin");
        user.setStatus("active");
        when(mapper.findByUsername("admin")).thenReturn(Optional.of(user));

        UserAuthCache cache = new UserAuthCache(mapper);
        assertTrue(cache.findActiveUser("admin").isPresent());
        assertTrue(cache.findActiveUser("admin").isPresent());
        verify(mapper, times(1)).findByUsername("admin");

        cache.invalidate("admin");
        assertTrue(cache.findActiveUser("admin").isPresent());
        verify(mapper, times(2)).findByUsername("admin");
    }
}
