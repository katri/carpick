package com.example.web;

import io.micronaut.context.annotation.Value;
import io.micronaut.http.cookie.Cookie;
import io.micronaut.http.cookie.SameSite;
import jakarta.inject.Singleton;

import java.util.Map;
import java.util.Optional;

@Singleton
final class FlashCookies {

    static final String NAME = "CARPICK_FLASH";
    static final String CODE_SAVE_SUCCESS = "SAVE_SUCCESS";

    private static final Map<String, String> KNOWN_CODES = Map.of(
            CODE_SAVE_SUCCESS, "Andmed on salvestatud."
    );

    private final boolean secure;

    FlashCookies(@Value("${carpick.cookies.secure:true}") boolean secure) {
        this.secure = secure;
    }

    Cookie saveSuccess() {
        return flashCode(CODE_SAVE_SUCCESS);
    }

    Cookie flashCode(String code) {
        if (!KNOWN_CODES.containsKey(code)) {
            throw new IllegalArgumentException("Unknown flash code: " + code);
        }
        return cookieWithAttributes(code, 60);
    }

    Cookie clear() {
        return cookieWithAttributes("", 0);
    }

    Optional<String> resolveSuccessMessage(Optional<String> flashCookie) {
        return flashCookie
                .filter(KNOWN_CODES::containsKey)
                .map(KNOWN_CODES::get);
    }

    private Cookie cookieWithAttributes(String value, int maxAge) {
        Cookie cookie = Cookie.of(NAME, value)
                .httpOnly(true)
                .sameSite(SameSite.Lax)
                .path("/")
                .maxAge(maxAge);
        return secure ? cookie.secure(true) : cookie;
    }
}