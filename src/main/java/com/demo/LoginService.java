package com.demo;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public class LoginService {
    private static final String VALID_USER = "admin";
    private static final String VALID_PASS = "password123";
    private static final int MAX_FAILURES = 3;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(5);
    private static final Map<String, LoginFailures> FAILURES_BY_USERNAME = new HashMap<>();

    private final Clock clock;

    public LoginService() {
        this(Clock.systemUTC());
    }

    LoginService(Clock clock) {
        this.clock = clock;
    }

    public String login(String username, String password) {
        if (!VALID_USER.equals(username) || password == null || password.isEmpty()) {
            return null;
        }

        synchronized (FAILURES_BY_USERNAME) {
            Instant now = clock.instant();
            LoginFailures failures = FAILURES_BY_USERNAME.get(username);
            if (failures != null && failures.lockedUntil != null) {
                if (now.isBefore(failures.lockedUntil)) {
                    return null;
                }
                FAILURES_BY_USERNAME.remove(username);
            }

            if (VALID_PASS.equals(password)) {
                FAILURES_BY_USERNAME.remove(username);
                return "TOKEN-" + now.toEpochMilli();
            }

            failures = FAILURES_BY_USERNAME.computeIfAbsent(username, key -> new LoginFailures());
            failures.count++;
            if (failures.count == MAX_FAILURES) {
                failures.lockedUntil = now.plus(LOCK_DURATION);
            }
            return null;
        }
    }

    private static final class LoginFailures {
        private int count;
        private Instant lockedUntil;
    }
}
