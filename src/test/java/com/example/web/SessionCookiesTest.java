package com.example.web;

import io.micronaut.http.cookie.Cookie;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionCookiesTest {

    private static final String TEST_SECRET =
            "test-only-session-signing-secret-32-bytes-minimum";

    private static final String VALID_SESSION_ID =
            "0123456789abcdef0123456789abcdef";

    private static final long MAX_INACTIVE_SECONDS = 1800;

    private final SessionCookies sessionCookies =
            SessionCookies.forTests(false, TEST_SECRET, MAX_INACTIVE_SECONDS);

    @Test
    void signedCookieRoundTripsToOriginalSessionId() {
        Cookie cookie = sessionCookies.sessionCookie(VALID_SESSION_ID);

        assertEquals(
                VALID_SESSION_ID,
                sessionCookies.resolveOrCreate(
                        Optional.of(cookie.getValue())
                )
        );
    }

    @Test
    void rejectsUnsignedButWellFormedSessionId() {
        String resolved = sessionCookies.resolveOrCreate(
                Optional.of(VALID_SESSION_ID)
        );

        assertTrue(resolved.matches("[a-f0-9]{32}"));
        assertFalse(VALID_SESSION_ID.equals(resolved));
    }

    @Test
    void rejectsLegacyCookieWithoutExpirySegment() {
        Cookie withExpiry = sessionCookies.sessionCookie(VALID_SESSION_ID);
        int lastDot = withExpiry.getValue().lastIndexOf('.');
        String legacyTwoPart = withExpiry.getValue().substring(0, lastDot);

        String resolved = sessionCookies.resolveOrCreate(
                Optional.of(legacyTwoPart)
        );

        assertTrue(resolved.matches("[a-f0-9]{32}"));
        assertFalse(VALID_SESSION_ID.equals(resolved));
    }

    @Test
    void rejectsCookieWithTamperedSessionId() {
        String signedValue =
                sessionCookies.sessionCookie(VALID_SESSION_ID).getValue();

        String tamperedValue =
                "ffffffffffffffffffffffffffffffff"
                        + signedValue.substring(32);

        String resolved = sessionCookies.resolveOrCreate(
                Optional.of(tamperedValue)
        );

        assertTrue(resolved.matches("[a-f0-9]{32}"));
        assertFalse(VALID_SESSION_ID.equals(resolved));
    }

    @Test
    void rejectsCookieWithTamperedSignature() {
        String signedValue =
                sessionCookies.sessionCookie(VALID_SESSION_ID).getValue();

        char replacement =
                signedValue.charAt(signedValue.length() - 1) == '0'
                        ? '1' : '0';

        String tamperedValue =
                signedValue.substring(0, signedValue.length() - 1)
                        + replacement;

        String resolved = sessionCookies.resolveOrCreate(
                Optional.of(tamperedValue)
        );

        assertTrue(resolved.matches("[a-f0-9]{32}"));
        assertFalse(VALID_SESSION_ID.equals(resolved));
    }

    @Test
    void rejectsExpiredCookie() {
        Clock start = Clock.fixed(
                Instant.parse("2026-01-01T12:00:00Z"),
                ZoneOffset.UTC
        );
        SessionCookies atStart = SessionCookies.forTests(
                false,
                TEST_SECRET,
                60,
                start
        );
        Cookie cookie = atStart.sessionCookie(VALID_SESSION_ID);

        Clock afterExpiry = Clock.offset(start, Duration.ofSeconds(61));
        SessionCookies after = SessionCookies.forTests(
                false,
                TEST_SECRET,
                60,
                afterExpiry
        );

        String resolved = after.resolveOrCreate(
                Optional.of(cookie.getValue())
        );

        assertTrue(resolved.matches("[a-f0-9]{32}"));
        assertFalse(VALID_SESSION_ID.equals(resolved));
    }

    @Test
    void createsSessionIdWhenCookieIsMissing() {
        String created = sessionCookies.resolveOrCreate(Optional.empty());

        assertTrue(created.matches("[a-f0-9]{32}"));
    }

    @Test
    void createsSessionIdWhenCookieIsMalformed() {
        String created = sessionCookies.resolveOrCreate(
                Optional.of("not-a-session-cookie")
        );

        assertTrue(created.matches("[a-f0-9]{32}"));
    }

    @Test
    void differentSecretsCannotValidateEachOthersCookies() {
        Cookie cookie =
                sessionCookies.sessionCookie(VALID_SESSION_ID);

        SessionCookies otherInstance = SessionCookies.forTests(
                false,
                "different-test-signing-secret-with-at-least-32-bytes",
                MAX_INACTIVE_SECONDS
        );

        String resolved = otherInstance.resolveOrCreate(
                Optional.of(cookie.getValue())
        );

        assertTrue(resolved.matches("[a-f0-9]{32}"));
        assertFalse(VALID_SESSION_ID.equals(resolved));
    }

    @Test
    void rejectsSigningSecretShorterThan32Bytes() {
        assertThrows(
                IllegalArgumentException.class,
                () -> SessionCookies.forTests(false, "too-short-secret", MAX_INACTIVE_SECONDS)
        );
    }

    @Test
    void rejectsBlankSigningSecret() {
        assertThrows(
                IllegalArgumentException.class,
                () -> SessionCookies.forTests(false, "   ", MAX_INACTIVE_SECONDS)
        );
    }

    @Test
    void rejectsMaxInactiveSecondsBelowOne() {
        assertThrows(
                IllegalArgumentException.class,
                () -> SessionCookies.forTests(false, TEST_SECRET, 0)
        );
    }

    @Test
    void rejectsCookieWithNonNumericExpirySegment() {
        String forged = VALID_SESSION_ID + ".not-a-timestamp.abcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcd";

        String resolved = sessionCookies.resolveOrCreate(Optional.of(forged));

        assertTrue(resolved.matches("[a-f0-9]{32}"));
        assertFalse(VALID_SESSION_ID.equals(resolved));
    }

    @Test
    void reissuedCookieExtendsSessionWithNewExpiry() {
        Clock start = Clock.fixed(
                Instant.parse("2026-06-01T10:00:00Z"),
                ZoneOffset.UTC
        );
        SessionCookies atStart = SessionCookies.forTests(
                false, TEST_SECRET, 120, start
        );

        Cookie first = atStart.sessionCookie(VALID_SESSION_ID);
        assertEquals(VALID_SESSION_ID, atStart.resolveOrCreate(Optional.of(first.getValue())));

        Clock later = Clock.offset(start, Duration.ofSeconds(30));
        SessionCookies midSession = SessionCookies.forTests(
                false, TEST_SECRET, 120, later
        );
        Cookie renewed = midSession.sessionCookie(VALID_SESSION_ID);

        assertTrue(renewed.getValue().startsWith(VALID_SESSION_ID + "."));
        assertFalse(first.getValue().equals(renewed.getValue()));
        assertEquals(
                VALID_SESSION_ID,
                midSession.resolveOrCreate(Optional.of(renewed.getValue()))
        );
    }

    @Test
    void sessionCookieHasExpectedSecurityAttributes() {
        Cookie cookie =
                sessionCookies.sessionCookie(VALID_SESSION_ID);

        assertFalse(cookie.isSecure());
        assertTrue(cookie.isHttpOnly());
        assertEquals("/", cookie.getPath());
        assertEquals(MAX_INACTIVE_SECONDS, cookie.getMaxAge());

        assertTrue(
                cookie.getValue().startsWith(VALID_SESSION_ID + ".")
        );
    }

    @Test
    void sessionCookieHonoursSecureFlag() {
        SessionCookies secure =
                SessionCookies.forTests(true, TEST_SECRET, MAX_INACTIVE_SECONDS);

        assertTrue(
                secure.sessionCookie(VALID_SESSION_ID).isSecure()
        );
    }

    @Test
    void refusesToSignMalformedSessionIds() {
        assertThrows(
                IllegalArgumentException.class,
                () -> sessionCookies.sessionCookie(
                        "not-a-valid-session-id"
                )
        );
    }
}