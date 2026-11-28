package com.example.web;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionCookiesTest {

    private final SessionCookies sessionCookies = new SessionCookies(false);

    @Test
    void reusesExistingValidSessionId() {
        String valid = "0123456789abcdef0123456789abcdef";
        assertEquals(valid, sessionCookies.resolveOrCreate(Optional.of(valid)));
    }

    @Test
    void createsUuidWhenCookieInvalid() {
        String created = sessionCookies.resolveOrCreate(Optional.of("abc"));
        assertTrue(created.matches("[a-f0-9]{32}"));
        assertFalse(created.equals("abc"));
    }

    @Test
    void createsUuidWhenMissing() {
        String created = sessionCookies.resolveOrCreate(Optional.empty());
        assertTrue(created.matches("[a-f0-9]{32}"));
    }

    @Test
    void createsUuidWhenCookieBlank() {
        String created = sessionCookies.resolveOrCreate(Optional.of("   "));
        assertTrue(created.matches("[a-f0-9]{32}"));
    }

    @Test
    void sessionCookieHonoursSecureFlag() {
        SessionCookies secure = new SessionCookies(true);
        assertTrue(secure.sessionCookie("0123456789abcdef0123456789abcdef").isSecure());
    }
}