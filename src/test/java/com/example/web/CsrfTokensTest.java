package com.example.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CsrfTokensTest {

  private static final String SECRET = "test-only-session-signing-secret-32-bytes-minimum";

  @Test
  void tokenIsStableForSession() {
    CsrfTokens tokens = CsrfTokens.forTests(SECRET);
    String session = "0123456789abcdef0123456789abcdef";
    assertEquals(tokens.tokenFor(session), tokens.tokenFor(session)); // stable per session
  }

  @Test
  void tokenDiffersAcrossSessions() {
    CsrfTokens tokens = CsrfTokens.forTests(SECRET);
    String a = tokens.tokenFor("0123456789abcdef0123456789abcdef");
    String b = tokens.tokenFor("fedcba9876543210fedcba9876543210");
    assertNotEquals(a, b);
  }

  @Test
  void rejectsMissingOrWrongToken() {
    CsrfTokens tokens = CsrfTokens.forTests(SECRET);
    String session = "0123456789abcdef0123456789abcdef";
    String valid = tokens.tokenFor(session);
    assertTrue(tokens.isValid(session, valid));
    assertFalse(tokens.isValid(session, null));
    assertFalse(tokens.isValid(session, ""));
    assertFalse(tokens.isValid(session, valid + "0"));
  }
}
