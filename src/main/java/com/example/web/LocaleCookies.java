package com.example.web;

import io.micronaut.context.annotation.Value;
import io.micronaut.http.cookie.Cookie;
import io.micronaut.http.cookie.SameSite;
import jakarta.inject.Singleton;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Singleton
public final class LocaleCookies {

    static final String NAME = "CARPICK_LANG";
    static final String DEFAULT_LANG = "et";
    private static final Set<String> SUPPORTED = Set.of("et", "en");

    private final boolean secure;

    LocaleCookies(@Value("${carpick.cookies.secure:true}") boolean secure) {
        this.secure = secure;
    }

    Optional<String> normalize(Optional<String> raw) {
        return raw
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(SUPPORTED::contains);
    }

    Locale toLocale(String lang) {
        return Locale.forLanguageTag(lang);
    }

    Locale defaultLocale() {
        return toLocale(DEFAULT_LANG);
    }

    String currentLangCode(Optional<String> raw) {
        return normalize(raw).orElse(DEFAULT_LANG);
    }

    Cookie languageCookie(String lang) {
        if (!SUPPORTED.contains(lang)) {
            throw new IllegalArgumentException("Unsupported language: " + lang);
        }
        Cookie cookie = Cookie.of(NAME, lang)
                .httpOnly(false)
                .sameSite(SameSite.Lax)
                .path("/")
                .maxAge(60L * 60 * 24 * 365);
        return secure ? cookie.secure(true) : cookie;
    }
}