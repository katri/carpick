package com.example.web;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocaleCookiesTest {

    @Test
    void normalizesSupportedLanguages() {
        LocaleCookies cookies = new LocaleCookies(false);
        assertEquals(Optional.of("et"), cookies.normalize(Optional.of(" ET ")));
        assertEquals(Optional.of("en"), cookies.normalize(Optional.of("EN")));
        assertTrue(cookies.normalize(Optional.of("fr")).isEmpty());
        assertTrue(cookies.normalize(Optional.empty()).isEmpty());
    }

    @Test
    void defaultLocaleIsEstonian() {
        LocaleCookies cookies = new LocaleCookies(false);
        assertEquals("et", cookies.defaultLocale().getLanguage());
        assertEquals(LocaleCookies.DEFAULT_LANG, cookies.currentLangCode(Optional.empty()));
        assertEquals("en", cookies.currentLangCode(Optional.of("en")));
    }

    @Test
    void rejectsUnsupportedLanguageCookie() {
        LocaleCookies cookies = new LocaleCookies(false);
        assertThrows(IllegalArgumentException.class, () -> cookies.languageCookie("de"));
    }

    @Test
    void languageCookieCanBeSecure() {
        LocaleCookies cookies = new LocaleCookies(true);
        assertTrue(cookies.languageCookie("et").isSecure());
    }
}