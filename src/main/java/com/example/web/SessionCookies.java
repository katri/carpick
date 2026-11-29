package com.example.web;

import io.micronaut.context.annotation.Value;
import io.micronaut.http.cookie.Cookie;
import io.micronaut.http.cookie.SameSite;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Singleton
public final class SessionCookies {

    static final String NAME = "CARPICK_SESSION";

    private static final String SESSION_ID_PATTERN = "[a-f0-9]{32}";
    private static final Pattern SIGNED_COOKIE_PATTERN =
            Pattern.compile("^([a-f0-9]{32})\\.(\\d{1,20})\\.([a-f0-9]{64})$");

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int MIN_SECRET_LENGTH_BYTES = 32;

    private final boolean secure;
    private final SecretKeySpec signingKey;
    private final long maxInactiveSeconds;
    private final Clock clock;

    @Inject
    SessionCookies(
            @Value("${carpick.cookies.secure:true}") boolean secure,
            @Value("${carpick.cookies.secret:carpick-local-development-session-secret-change-me}") String secret,
            @Value("${carpick.session.max-inactive-seconds:1800}") long maxInactiveSeconds
    ) {
        this(secure, secret, maxInactiveSeconds, Clock.systemUTC());
    }

    static SessionCookies forTests(
            boolean secure,
            String secret,
            long maxInactiveSeconds
    ) {
        return new SessionCookies(secure, secret, maxInactiveSeconds, Clock.systemUTC());
    }

    static SessionCookies forTests(
            boolean secure,
            String secret,
            long maxInactiveSeconds,
            Clock clock
    ) {
        return new SessionCookies(secure, secret, maxInactiveSeconds, clock);
    }

    private SessionCookies(
            boolean secure,
            String secret,
            long maxInactiveSeconds,
            Clock clock
    ) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException(
                    "carpick.cookies.secret must contain at least 32 UTF-8 bytes"
            );
        }

        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);

        if (secretBytes.length < MIN_SECRET_LENGTH_BYTES) {
            throw new IllegalArgumentException(
                    "carpick.cookies.secret must contain at least 32 UTF-8 bytes"
            );
        }

        if (maxInactiveSeconds < 1) {
            throw new IllegalArgumentException(
                    "carpick.session.max-inactive-seconds must be at least 1"
            );
        }

        this.secure = secure;
        this.signingKey = new SecretKeySpec(secretBytes, HMAC_ALGORITHM);
        this.maxInactiveSeconds = maxInactiveSeconds;
        this.clock = clock;
    }

    String resolveOrCreate(Optional<String> cookieValue) {
        return cookieValue
                .flatMap(this::verifiedSessionId)
                .orElseGet(SessionCookies::newSessionId);
    }

    Cookie sessionCookie(String sessionId) {
        if (sessionId == null || !sessionId.matches(SESSION_ID_PATTERN)) {
            throw new IllegalArgumentException("Invalid session ID");
        }

        long expiresAtEpochSeconds =
                clock.instant().getEpochSecond() + maxInactiveSeconds;

        String payload = sessionId + "." + expiresAtEpochSeconds;
        String signedValue = payload + "." + sign(payload);

        Cookie cookie = Cookie.of(NAME, signedValue)
                .httpOnly(true)
                .sameSite(SameSite.Lax)
                .path("/")
                .maxAge(maxInactiveSeconds);

        return secure ? cookie.secure(true) : cookie;
    }

    private Optional<String> verifiedSessionId(String cookieValue) {
        if (cookieValue == null) {
            return Optional.empty();
        }

        Matcher matcher = SIGNED_COOKIE_PATTERN.matcher(cookieValue);

        if (!matcher.matches()) {
            return Optional.empty();
        }

        String sessionId = matcher.group(1);
        long expiresAtEpochSeconds;
        try {
            expiresAtEpochSeconds = Long.parseLong(matcher.group(2));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }

        String payload = sessionId + "." + expiresAtEpochSeconds;

        byte[] expectedSignature =
                sign(payload).getBytes(StandardCharsets.US_ASCII);

        byte[] suppliedSignature =
                matcher.group(3).getBytes(StandardCharsets.US_ASCII);

        if (!MessageDigest.isEqual(expectedSignature, suppliedSignature)) {
            return Optional.empty();
        }

        if (expiresAtEpochSeconds < clock.instant().getEpochSecond()) {
            return Optional.empty();
        }

        return Optional.of(sessionId);
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(signingKey);

            byte[] signature = mac.doFinal(
                    payload.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(signature);

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "Unable to sign session cookie", e
            );
        }
    }

    private static String newSessionId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}