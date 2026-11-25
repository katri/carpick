package com.example.web;

import io.micronaut.http.cookie.Cookie;
import io.micronaut.http.cookie.SameSite;

import java.util.Optional;
import java.util.UUID;

final class SessionCookies {

    static final String NAME = "CARPICK_SESSION";

    private SessionCookies() {
    }

    static String resolveOrCreate(Optional<String> cookieValue) {
        return cookieValue
                .filter(value -> !value.isBlank())
                .orElseGet(() -> UUID.randomUUID().toString().replace("-", ""));
    }

    static Cookie sessionCookie(String sessionId) {
        return Cookie.of(NAME, sessionId)
                .httpOnly(true)
                .sameSite(SameSite.Lax)
                .path("/");
    }
}