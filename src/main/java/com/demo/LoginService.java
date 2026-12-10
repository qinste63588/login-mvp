package com.demo;

public class LoginService {
    private static final String VALID_USER = "admin";
    private static final String VALID_PASS = "password123";

    public String login(String username, String password) {
        if (username == null || username.isEmpty()
                || password == null || password.isEmpty()) {
            return null;
        }

        if (VALID_USER.equals(username) && VALID_PASS.equals(password)) {
            return "TOKEN-" + System.currentTimeMillis();
        }

        return null;
    }
}