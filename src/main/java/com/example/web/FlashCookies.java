package com.example.web;

import io.micronaut.context.annotation.Value;
import io.micronaut.http.cookie.Cookie;
import io.micronaut.http.cookie.SameSite;
import jakarta.inject.Singleton;

import java.util.Optional;
import java.util.Set;

@Singleton
public final class FlashCookies {

    static final String NAME = "CARPICK_FLASH";
    static final String CODE_SAVE_SUCCESS = "SAVE_SUCCESS";

    private static final Set<String> KNOWN_CODES = Set.of(CODE_SAVE_SUCCESS);

    private final boolean secure;

    FlashCookies(@Value("${carpick.cookies.secure:true}") boolean secure) {
        this.secure = secure;
    }

    Cookie saveSuccess() {
        return flashCode(CODE_SAVE_SUCCESS);
    }

    Cookie flashCode(String code) {
        if (!KNOWN_CODES.contains(code)) {
            throw new IllegalArgumentException("Unknown flash code: " + code);
        }
        return cookieWithAttributes(code, 60);
    }

    Cookie clear() {
        return cookieWithAttributes("", 0);
    }

    Optional<String> resolveFlashCode(Optional<String> flashCookie) {
        return flashCookie.filter(KNOWN_CODES::contains);
    }

    String flashMessageKey(String code) {
        if (CODE_SAVE_SUCCESS.equals(code)) {
            return "flash.saveSuccess";
        }
        throw new IllegalArgumentException("Unknown flash code: " + code);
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