package com.example.inspection.controller;

import com.example.inspection.model.User;
import com.example.inspection.service.LoginAttemptService;
import com.example.inspection.mapper.UserMapper;
import com.example.inspection.util.JwtUtil;
import com.example.inspection.util.PasswordEncoderUtil;
import com.example.inspection.service.UserAuthCache;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class UserController {
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int MAX_PASSWORD_LENGTH = 72;
    private static final int MAX_USERNAME_LENGTH = 64;
    private static final int MAX_NAME_LENGTH = 64;
    private static final Set<String> ALLOWED_ROLES = Set.of("admin", "user");
    private static final Set<String> ALLOWED_STATUSES = Set.of("active", "pending");

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoderUtil passwordEncoderUtil;
    private final UserAuthCache userAuthCache;
    private final LoginAttemptService loginAttemptService;

    public UserController(UserMapper userMapper,
                          JwtUtil jwtUtil,
                          PasswordEncoderUtil passwordEncoderUtil,
                          UserAuthCache userAuthCache,
                          LoginAttemptService loginAttemptService) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
        this.passwordEncoderUtil = passwordEncoderUtil;
        this.userAuthCache = userAuthCache;
        this.loginAttemptService = loginAttemptService;
    }

    // 登录 - 使用加密验证
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody User loginRequest, HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();

        if (isBlank(loginRequest.getUsername()) || isBlank(loginRequest.getPassword())) {
            response.put("success", false);
            response.put("message", "用户名和密码不能为空");
            return response;
        }

        String username = loginRequest.getUsername().trim();
        String ip = getClientIp(httpRequest);

        if (loginAttemptService.isIpBlocked(ip)) {
            response.put("success", false);
            response.put("message", "该网络地址因多次登录失败已被暂时限制，请 15 分钟后再试");
            return response;
        }
        if (loginAttemptService.isLocked(username)) {
            long minutes = loginAttemptService.getRemainingLockMinutes(username);
            response.put("success", false);
            response.put("message", "账号因多次登录失败已被锁定，请 " + minutes + " 分钟后再试");
            return response;
        }

        return userMapper.findByUsername(username)
                .map(user -> {
                    if (!passwordEncoderUtil.matches(loginRequest.getPassword(), user.getPassword())) {
                        loginAttemptService.recordFailure(username, ip);
                        response.put("success", false);
                        response.put("message", "用户名或密码错误");
                        return response;
                    }

                    if (!"active".equals(user.getStatus())) {
                        response.put("success", false);
                        response.put("message", "账号待管理员审批中，请稍后再试");
                        return response;
                    }

                    loginAttemptService.recordSuccess(username);
                    String token = jwtUtil.generateToken(user.getUsername(), user.getRole());

                    response.put("success", true);
                    response.put("token", token);

                    Map<String, Object> userData = new HashMap<>();
                    userData.put("id", user.getId());
                    userData.put("username", user.getUsername());
                    userData.put("name", user.getName());
                    userData.put("role", user.getRole());
                    response.put("user", userData);

                    return response;
                })
                .orElseGet(() -> {
                    loginAttemptService.recordFailure(username, ip);
                    response.put("success", false);
                    response.put("message", "用户名或密码错误");
                    return response;
                });
    }

    // 注册 - 保存加密密码
    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody User registerRequest) {
        String usernameError = validateUsername(registerRequest.getUsername());
        if (usernameError != null) return fail(usernameError);

        String passwordError = validatePassword(registerRequest.getPassword());
        if (passwordError != null) return fail(passwordError);

        String username = registerRequest.getUsername().trim();
        String name = normalizeName(registerRequest.getName());
        if (name.length() > MAX_NAME_LENGTH) {
            return fail("姓名长度不能超过 " + MAX_NAME_LENGTH + " 个字符");
        }

        if (userMapper.findByUsername(username).isPresent()) {
            return fail("用户名已存在");
        }

        User newUser = new User();
        newUser.setUsername(username);
        newUser.setPassword(passwordEncoderUtil.encode(registerRequest.getPassword()));
        newUser.setRole("user");
        newUser.setStatus("pending");
        newUser.setName(name);

        userMapper.insert(newUser);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "注册成功，请等待管理员审批");
        return response;
    }

    @GetMapping("/users")
    public List<User> getAllUsers() {
        return userMapper.findAll();
    }

    @PostMapping("/users")
    public Map<String, Object> createUser(@RequestBody User user) {
        String usernameError = validateUsername(user.getUsername());
        if (usernameError != null) return fail(usernameError);

        String passwordError = validatePassword(user.getPassword());
        if (passwordError != null) return fail(passwordError);

        String username = user.getUsername().trim();
        String role = user.getRole() == null ? "user" : user.getRole().trim();
        String status = user.getStatus() == null ? "active" : user.getStatus().trim();
        String name = normalizeName(user.getName());

        if (!ALLOWED_ROLES.contains(role)) return fail("无效的用户角色");
        if (!ALLOWED_STATUSES.contains(status)) return fail("无效的用户状态");
        if (name.length() > MAX_NAME_LENGTH) return fail("姓名长度不能超过 " + MAX_NAME_LENGTH + " 个字符");

        if (userMapper.findByUsername(username).isPresent()) {
            return fail("用户名已存在");
        }

        user.setUsername(username);
        user.setName(name);
        user.setRole(role);
        user.setStatus(status);
        user.setPassword(passwordEncoderUtil.encode(user.getPassword()));

        userMapper.insert(user);
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("user", user);
        return response;
    }

    @PutMapping("/users/{id}")
    public Map<String, Object> updateUser(@PathVariable Long id,
                                          @RequestBody User userDetails,
                                          Authentication authentication) {
        return userMapper.findById(id)
                .map(user -> {
                    String oldUsername = user.getUsername();
                    boolean wasActiveAdmin = isActiveAdmin(user);

                    if (userDetails.getUsername() != null) {
                        String usernameError = validateUsername(userDetails.getUsername());
                        if (usernameError != null) return fail(usernameError);
                        String newUsername = userDetails.getUsername().trim();
                        if (!newUsername.equals(user.getUsername())) {
                            if (userMapper.findByUsername(newUsername).isPresent()) {
                                return fail("用户名已存在");
                            }
                            user.setUsername(newUsername);
                        }
                    }

                    if (!isBlank(userDetails.getPassword())) {
                        String passwordError = validatePassword(userDetails.getPassword());
                        if (passwordError != null) return fail(passwordError);
                        user.setPassword(passwordEncoderUtil.encode(userDetails.getPassword()));
                    }

                    String targetRole = userDetails.getRole() != null ? userDetails.getRole().trim() : user.getRole();
                    String targetStatus = userDetails.getStatus() != null ? userDetails.getStatus().trim() : user.getStatus();

                    if (!ALLOWED_ROLES.contains(targetRole)) return fail("无效的用户角色");
                    if (!ALLOWED_STATUSES.contains(targetStatus)) return fail("无效的用户状态");

                    if (authentication != null
                            && oldUsername.equals(authentication.getName())
                            && !"active".equals(targetStatus)) {
                        return fail("不能禁用当前登录账号");
                    }

                    boolean willBeActiveAdmin = "admin".equals(targetRole) && "active".equals(targetStatus);
                    if (wasActiveAdmin && !willBeActiveAdmin && userMapper.countActiveAdmins() <= 1) {
                        return fail("系统至少需要保留一名正常状态的管理员");
                    }

                    user.setRole(targetRole);
                    user.setStatus(targetStatus);

                    if (userDetails.getName() != null) {
                        String name = normalizeName(userDetails.getName());
                        if (name.length() > MAX_NAME_LENGTH) {
                            return fail("姓名长度不能超过 " + MAX_NAME_LENGTH + " 个字符");
                        }
                        user.setName(name);
                    }

                    userMapper.update(user);
                    userAuthCache.invalidate(oldUsername);
                    userAuthCache.invalidate(user.getUsername());
                    Map<String, Object> response = new HashMap<>();
                    response.put("success", true);
                    response.put("user", user);
                    return response;
                })
                .orElseGet(() -> fail("用户不存在"));
    }

    @DeleteMapping("/users/{id}")
    public Map<String, Object> deleteUser(@PathVariable Long id, Authentication authentication) {
        User target = userMapper.findById(id).orElse(null);
        if (target == null) {
            return fail("用户不存在");
        }
        if (authentication != null && target.getUsername().equals(authentication.getName())) {
            return fail("不能删除当前登录账号");
        }
        if (isActiveAdmin(target) && userMapper.countActiveAdmins() <= 1) {
            return fail("系统至少需要保留一名正常状态的管理员");
        }

        userAuthCache.invalidate(target.getUsername());
        userMapper.deleteById(id);
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        return response;
    }

    private boolean isActiveAdmin(User user) {
        return user != null && "admin".equals(user.getRole()) && "active".equals(user.getStatus());
    }

    private String validateUsername(String username) {
        if (isBlank(username)) return "用户名不能为空";
        String trimmed = username.trim();
        if (trimmed.length() > MAX_USERNAME_LENGTH) return "用户名长度不能超过 " + MAX_USERNAME_LENGTH + " 个字符";
        if (trimmed.matches(".*\\s+.*")) return "用户名不能包含空白字符";
        return null;
    }

    private String validatePassword(String password) {
        if (isBlank(password)) return "密码不能为空";
        if (password.length() < MIN_PASSWORD_LENGTH) return "密码长度不能少于 " + MIN_PASSWORD_LENGTH + " 位";
        if (password.length() > MAX_PASSWORD_LENGTH) return "密码长度不能超过 " + MAX_PASSWORD_LENGTH + " 位";
        return null;
    }

    private String normalizeName(String name) {
        return name == null ? "" : name.trim();
    }

    private Map<String, Object> fail(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    String getClientIp(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        // 仅当直连来源是本机或内网反代（如 Docker Nginx）时，才采信代理头，防止公网伪造 X-Forwarded-For 绕过限流。
        if (isTrustedProxy(remoteAddr)) {
            String realIp = request.getHeader("X-Real-IP");
            if (realIp != null && !realIp.isBlank()) {
                return realIp.trim();
            }
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                String[] hops = forwarded.split(",");
                for (int i = hops.length - 1; i >= 0; i--) {
                    String candidate = hops[i].trim();
                    if (!candidate.isEmpty()) {
                        return candidate;
                    }
                }
            }
        }
        return remoteAddr;
    }

    private boolean isTrustedProxy(String ip) {
        if (ip == null || ip.isBlank()) return false;
        try {
            InetAddress addr = InetAddress.getByName(ip.trim());
            return addr.isLoopbackAddress() || addr.isSiteLocalAddress() || addr.isLinkLocalAddress();
        } catch (UnknownHostException e) {
            return false;
        }
    }
}
