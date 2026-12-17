package com.demo;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginServiceTest {
    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    private final LoginService loginService = serviceAt(START);

    @AfterEach
    void resetAccount() {
        serviceAt(START.plusSeconds(600)).login("admin", "password123");
    }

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

    @Test
    @DisplayName("TC-005 连续三次密码错误后拒绝正确密码")
    void locksAccountAfterThreeWrongPasswords() {
        assertNull(loginService.login("admin", "wrongpass"));
        assertNull(loginService.login("admin", "wrongpass"));
        assertNull(loginService.login("admin", "wrongpass"));

        LoginService anotherService = serviceAt(START);
        assertNull(anotherService.login("admin", "password123"));
    }

    @Test
    @DisplayName("TC-006 锁定满五分钟后自动解锁")
    void unlocksAccountAfterFiveMinutes() {
        assertNull(loginService.login("admin", "wrongpass"));
        assertNull(loginService.login("admin", "wrongpass"));
        assertNull(loginService.login("admin", "wrongpass"));

        LoginService beforeExpiry = serviceAt(START.plusSeconds(299));
        assertNull(beforeExpiry.login("admin", "password123"));
        assertNull(beforeExpiry.login("admin", "wrongpass"));

        LoginService atExpiry = serviceAt(START.plusSeconds(300));
        assertNull(atExpiry.login("admin", "wrongpass"));
        assertNotNull(atExpiry.login("admin", "password123"));
    }

    @Test
    @DisplayName("TC-007 登录成功后清零失败次数")
    void successfulLoginResetsFailureCount() {
        assertNull(loginService.login("admin", "wrongpass"));
        assertNull(loginService.login("admin", "wrongpass"));
        assertNotNull(loginService.login("admin", "password123"));

        assertNull(loginService.login("admin", "wrongpass"));
        assertNull(loginService.login("admin", "wrongpass"));
        assertNotNull(loginService.login("admin", "password123"));
    }

    @Test
    @DisplayName("TC-008 空密码和未知账号不计入已有账号的失败次数")
    void invalidInputsDoNotCountAgainstExistingAccount() {
        assertNull(loginService.login("admin", "wrongpass"));
        assertNull(loginService.login("admin", "wrongpass"));

        assertNull(loginService.login("admin", null));
        assertNull(loginService.login("admin", ""));
        assertNull(loginService.login("unknown_user", "wrongpass"));
        assertNotNull(loginService.login("admin", "password123"));
    }

    // TC-009 对应 LOGIN-4 的 AC-2 和 AC-3，分别验证到期前、到期时和到期后。
    @ParameterizedTest(name = "TC-009 锁定后第 {0} 秒，允许登录 = {1}")
    @CsvSource({"299,false", "300,true", "301,true"})
    void checksLockoutExpiryBoundary(int seconds, boolean allowed) {
        for (int attempt = 0; attempt < 3; attempt++) {
            assertNull(loginService.login("admin", "wrongpass"));
        }

        LoginService service = serviceAt(START.plusSeconds(seconds));
        String token = service.login("admin", "password123");
        if (allowed) {
            assertNotNull(token);
            assertTrue(token.startsWith("TOKEN-"));
        } else {
            assertNull(token);
        }
    }

    private static LoginService serviceAt(Instant time) {
        return new LoginService(Clock.fixed(time, ZoneOffset.UTC));
    }
}
