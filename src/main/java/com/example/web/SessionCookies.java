package com.example.web;

import io.micronaut.context.annotation.Value;
import io.micronaut.http.cookie.Cookie;
import io.micronaut.http.cookie.SameSite;
import jakarta.inject.Singleton;

import java.util.Optional;
import java.util.UUID;

@Singleton
final class SessionCookies {

    static final String NAME = "CARPICK_SESSION";

    private static final String SESSION_ID_PATTERN = "[a-f0-9]{32}";

    private final boolean secure;

    SessionCookies(@Value("${carpick.cookies.secure:true}") boolean secure) {
        this.secure = secure;
    }

    String resolveOrCreate(Optional<String> cookieValue) {
        return cookieValue
                .filter(value -> value.matches(SESSION_ID_PATTERN))
                .orElseGet(() -> UUID.randomUUID().toString().replace("-", ""));
    }

    Cookie sessionCookie(String sessionId) {
        Cookie cookie = Cookie.of(NAME, sessionId)
                .httpOnly(true)
                .sameSite(SameSite.Lax)
                .path("/");
        return secure ? cookie.secure(true) : cookie;
    }
}