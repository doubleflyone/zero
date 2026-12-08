package com.example.inspection.controller;

import com.example.inspection.mapper.UserMapper;
import com.example.inspection.model.User;
import com.example.inspection.service.LoginAttemptService;
import com.example.inspection.service.UserAuthCache;
import com.example.inspection.util.JwtUtil;
import com.example.inspection.util.PasswordEncoderUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserControllerTest {
    private UserMapper userMapper;
    private JwtUtil jwtUtil;
    private PasswordEncoderUtil passwordEncoderUtil;
    private UserAuthCache userAuthCache;
    private LoginAttemptService loginAttemptService;
    private UserController controller;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        jwtUtil = mock(JwtUtil.class);
        passwordEncoderUtil = mock(PasswordEncoderUtil.class);
        userAuthCache = mock(UserAuthCache.class);
        loginAttemptService = new LoginAttemptService();
        controller = new UserController(userMapper, jwtUtil, passwordEncoderUtil, userAuthCache, loginAttemptService);
    }

    @Test
    void blocksSelfDeletion() {
        User admin = user(1L, "admin", "admin", "active");
        when(userMapper.findById(1L)).thenReturn(Optional.of(admin));

        Map<String, Object> result = controller.deleteUser(1L, adminAuth("admin"));

        assertEquals(false, result.get("success"));
        verify(userMapper, never()).deleteById(any());
    }

    @Test
    void blocksDeletingLastActiveAdmin() {
        User otherAdmin = user(2L, "admin2", "admin", "active");
        when(userMapper.findById(2L)).thenReturn(Optional.of(otherAdmin));
        when(userMapper.countActiveAdmins()).thenReturn(1L);

        Map<String, Object> result = controller.deleteUser(2L, adminAuth("root"));

        assertEquals(false, result.get("success"));
        verify(userMapper, never()).deleteById(any());
    }

    @Test
    void blocksDemotingOrDisablingLastActiveAdmin() {
        User admin = user(1L, "admin", "admin", "active");
        when(userMapper.findById(1L)).thenReturn(Optional.of(admin));
        when(userMapper.countActiveAdmins()).thenReturn(1L);

        User demote = new User();
        demote.setRole("user");
        Map<String, Object> result = controller.updateUser(1L, demote, adminAuth("other-admin"));

        assertEquals(false, result.get("success"));
        verify(userMapper, never()).update(any());
    }

    @Test
    void rejectsShortPasswordAndInvalidRoleOnCreate() {
        User shortPwd = new User();
        shortPwd.setUsername("alice");
        shortPwd.setPassword("12345");
        assertEquals(false, controller.register(shortPwd).get("success"));
        assertEquals(false, controller.createUser(shortPwd).get("success"));

        User badRole = new User();
        badRole.setUsername("bob");
        badRole.setPassword("secret123");
        badRole.setRole("superadmin");
        assertEquals(false, controller.createUser(badRole).get("success"));
        verify(userMapper, never()).insert(any());
    }

    @Test
    void extractsClientIpSafelyAgainstSpoofedForwardedHeaders() {
        // Direct public connection: must ignore client-supplied X-Forwarded-For / X-Real-IP
        HttpServletRequest publicReq = mock(HttpServletRequest.class);
        when(publicReq.getRemoteAddr()).thenReturn("203.0.113.50");
        when(publicReq.getHeader("X-Real-IP")).thenReturn("1.2.3.4");
        when(publicReq.getHeader("X-Forwarded-For")).thenReturn("5.6.7.8");
        assertEquals("203.0.113.50", controller.getClientIp(publicReq));

        // Behind Docker/Nginx private proxy: prefer X-Real-IP overwritten by Nginx
        HttpServletRequest nginxReq = mock(HttpServletRequest.class);
        when(nginxReq.getRemoteAddr()).thenReturn("172.18.0.3");
        when(nginxReq.getHeader("X-Real-IP")).thenReturn("198.51.100.7");
        when(nginxReq.getHeader("X-Forwarded-For")).thenReturn("9.9.9.9, 198.51.100.7");
        assertEquals("198.51.100.7", controller.getClientIp(nginxReq));

        // Behind proxy without X-Real-IP: use rightmost hop appended by proxy, not spoofed index 0
        HttpServletRequest xffOnlyReq = mock(HttpServletRequest.class);
        when(xffOnlyReq.getRemoteAddr()).thenReturn("127.0.0.1");
        when(xffOnlyReq.getHeader("X-Real-IP")).thenReturn(null);
        when(xffOnlyReq.getHeader("X-Forwarded-For")).thenReturn("9.9.9.9, 198.51.100.9");
        assertEquals("198.51.100.9", controller.getClientIp(xffOnlyReq));
    }

    @Test
    void allowsDeletingNormalUser() {
        User normal = user(3L, "op1", "user", "active");
        when(userMapper.findById(3L)).thenReturn(Optional.of(normal));

        Map<String, Object> result = controller.deleteUser(3L, adminAuth("admin"));

        assertTrue(Boolean.TRUE.equals(result.get("success")));
        assertFalse(Boolean.FALSE.equals(result.get("success")));
        verify(userAuthCache).invalidate("op1");
        verify(userMapper).deleteById(3L);
    }

    private User user(Long id, String username, String role, String status) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        u.setRole(role);
        u.setStatus(status);
        return u;
    }

    private Authentication adminAuth(String username) {
        return new UsernamePasswordAuthenticationToken(
                username, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }
}
