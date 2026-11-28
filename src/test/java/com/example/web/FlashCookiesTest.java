package com.example.web;

import io.micronaut.http.cookie.Cookie;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlashCookiesTest {

    @Test
    void saveSuccessSetsKnownCode() {
        FlashCookies flash = new FlashCookies(false);
        Cookie cookie = flash.saveSuccess();
        assertEquals(FlashCookies.CODE_SAVE_SUCCESS, cookie.getValue());
        assertTrue(cookie.isHttpOnly());
    }

    @Test
    void resolveFlashCodeIgnoresUnknownValues() {
        FlashCookies flash = new FlashCookies(false);
        assertTrue(flash.resolveFlashCode(Optional.of(FlashCookies.CODE_SAVE_SUCCESS)).isPresent());
        assertFalse(flash.resolveFlashCode(Optional.of("NOPE")).isPresent());
        assertFalse(flash.resolveFlashCode(Optional.empty()).isPresent());
    }

    @Test
    void flashMessageKeyMapsKnownCodes() {
        FlashCookies flash = new FlashCookies(false);
        assertEquals("flash.saveSuccess", flash.flashMessageKey(FlashCookies.CODE_SAVE_SUCCESS));
    }

    @Test
    void unknownFlashCodeRejected() {
        FlashCookies flash = new FlashCookies(false);
        assertThrows(IllegalArgumentException.class, () -> flash.flashCode("UNKNOWN"));
        assertThrows(IllegalArgumentException.class, () -> flash.flashMessageKey("UNKNOWN"));
    }

    @Test
    void secureCookiesWhenConfigured() {
        FlashCookies flash = new FlashCookies(true);
        Cookie cookie = flash.saveSuccess();
        assertTrue(cookie.isSecure());
    }
}