package com.example.web;

import io.micronaut.context.annotation.Value;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Session-bound CSRF tokens for form POSTs (SameSite=Lax is not sufficient alone). */
@Singleton
public final class CsrfTokens {

  static final String FORM_FIELD = "csrfToken";

  private static final String SESSION_ID_PATTERN = "[a-f0-9]{32}";
  private static final String PREFIX = "csrf:";
  private static final String HMAC_ALGORITHM = "HmacSHA256";

  private final SecretKeySpec signingKey;

  @Inject
  CsrfTokens(
      @Value("${carpick.cookies.secret:carpick-local-development-session-secret-change-me}")
          String secret) {
    this(signingKeyFromSecret(secret));
  }

  CsrfTokens(SecretKeySpec signingKey) {
    this.signingKey = signingKey;
  }

  static CsrfTokens forTests(String secret) {
    return new CsrfTokens(signingKeyFromSecret(secret));
  }

  String tokenFor(String sessionId) {
    if (sessionId == null || !sessionId.matches(SESSION_ID_PATTERN)) {
      throw new IllegalArgumentException("Invalid session ID");
    }
    return sign(PREFIX + sessionId);
  }

  boolean isValid(String sessionId, String submittedToken) {
    if (sessionId == null || submittedToken == null || submittedToken.isBlank()) {
      return false;
    }
    String expected = tokenFor(sessionId);
    byte[] expectedBytes = expected.getBytes(StandardCharsets.US_ASCII);
    byte[] submittedBytes = submittedToken.trim().getBytes(StandardCharsets.US_ASCII);
    return MessageDigest.isEqual(expectedBytes, submittedBytes);
  }

  private String sign(String payload) {
    try {
      Mac mac = Mac.getInstance(HMAC_ALGORITHM);
      mac.init(signingKey);
      byte[] signature = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(signature);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("Unable to sign CSRF token", e);
    }
  }

  private static SecretKeySpec signingKeyFromSecret(String secret) {
    if (secret == null || secret.isBlank()) {
      throw new IllegalArgumentException(
          "carpick.cookies.secret must contain at least 32 UTF-8 bytes");
    }
    byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
    if (secretBytes.length < 32) {
      throw new IllegalArgumentException(
          "carpick.cookies.secret must contain at least 32 UTF-8 bytes");
    }
    return new SecretKeySpec(secretBytes, HMAC_ALGORITHM);
  }
}
