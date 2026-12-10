package com.demo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginServiceTest {
    private final LoginService loginService = new LoginService();

    @Test
    @DisplayName("TC-001 正确账号密码登录")
    void returnsTokenForValidCredentials() {
        String token = loginService.login("admin", "password123");

        assertNotNull(token);
        assertTrue(token.startsWith("TOKEN-"));
    }

    @Test
    @DisplayName("TC-002 错误密码登录")
    void rejectsWrongPassword() {
        assertAll(
                () -> assertNull(loginService.login("admin", "wrongpass")),
                () -> assertNull(loginService.login("admin", "Password123"))
        );
    }

    @Test
    @DisplayName("TC-003 用户名或密码为空")
    void rejectsMissingUsernameOrPassword() {
        assertAll(
                () -> assertNull(loginService.login(null, "password123")),
                () -> assertNull(loginService.login("", "password123")),
                () -> assertNull(loginService.login("admin", null)),
                () -> assertNull(loginService.login("admin", ""))
        );
    }

    @Test
    @DisplayName("TC-004 用户名不存在")
    void rejectsUnknownUsername() {
        assertNull(loginService.login("unknown_user", "password123"));
    }
}
