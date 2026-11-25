package com.example.web;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class SessionCookiesTest {

    @Test
    void reusesExistingCookieValue() {
        assertEquals("abc", SessionCookies.resolveOrCreate(Optional.of("abc")));
    }

    @Test
    void createsUuidWhenMissing() {
        String created = SessionCookies.resolveOrCreate(Optional.empty());
        assertFalse(created.isBlank());
    }

    @Test
    void createsUuidWhenCookieBlank() {
        String created = SessionCookies.resolveOrCreate(Optional.of("   "));
        assertFalse(created.isBlank());
    }
}