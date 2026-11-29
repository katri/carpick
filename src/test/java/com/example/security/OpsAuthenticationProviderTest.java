package com.example.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.micronaut.security.authentication.AuthenticationResponse;
import io.micronaut.security.authentication.UsernamePasswordCredentials;
import org.junit.jupiter.api.Test;

class OpsAuthenticationProviderTest {

  private static final String USER = "ops-test";
  private static final String PASS = "ops-test-password-used-only-in-unit-tests";

  @Test
  void acceptsConfiguredCredentials() {
    OpsAuthenticationProvider provider = new OpsAuthenticationProvider(USER, PASS);
    AuthenticationResponse response =
        provider.authenticate(null, new UsernamePasswordCredentials(USER, PASS));
    assertTrue(response.isAuthenticated());
    assertTrue(
        response
            .getAuthentication()
            .orElseThrow()
            .getRoles()
            .contains(OpsAuthenticationProvider.ROLE_OPS));
  }

  @Test
  void rejectsWrongPassword() {
    OpsAuthenticationProvider provider = new OpsAuthenticationProvider(USER, PASS);
    AuthenticationResponse response =
        provider.authenticate(null, new UsernamePasswordCredentials(USER, "nope"));
    assertFalse(response.isAuthenticated());
  }

  @Test
  void rejectsWrongUsername() {
    OpsAuthenticationProvider provider = new OpsAuthenticationProvider(USER, PASS);
    AuthenticationResponse response =
        provider.authenticate(null, new UsernamePasswordCredentials("other", PASS));
    assertFalse(response.isAuthenticated());
  }
}
