package com.example.security;

import io.micronaut.context.annotation.Value;
import io.micronaut.core.annotation.NonNull;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpRequest;
import io.micronaut.security.authentication.AuthenticationRequest;
import io.micronaut.security.authentication.AuthenticationResponse;
import io.micronaut.security.authentication.provider.HttpRequestAuthenticationProvider;
import jakarta.inject.Singleton;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/**
 * HTTP Basic credentials for operators (e.g. detailed {@code GET /health}). Not used by the public
 * contact form.
 */
@Singleton
public class OpsAuthenticationProvider implements HttpRequestAuthenticationProvider<Object> {

  static final String ROLE_OPS = "ROLE_OPS";

  private final byte[] expectedUsername;
  private final byte[] expectedPassword;

  OpsAuthenticationProvider(
      @Value("${carpick.ops.username}") String username,
      @Value("${carpick.ops.password}") String password) {
    if (username == null || username.isBlank()) {
      throw new IllegalArgumentException("carpick.ops.username must be set");
    }
    if (password == null || password.isBlank()) {
      throw new IllegalArgumentException("carpick.ops.password must be set");
    }
    this.expectedUsername = username.getBytes(StandardCharsets.UTF_8);
    this.expectedPassword = password.getBytes(StandardCharsets.UTF_8);
  }

  @Override
  public AuthenticationResponse authenticate(
      @Nullable HttpRequest<Object> request,
      @NonNull AuthenticationRequest<String, String> authRequest) {
    String identity = authRequest.getIdentity();
    String secret = authRequest.getSecret();
    if (identity == null || secret == null) {
      return AuthenticationResponse.failure();
    }
    boolean usernameMatches =
        constantTimeEquals(identity.getBytes(StandardCharsets.UTF_8), expectedUsername);
    boolean passwordMatches =
        constantTimeEquals(secret.getBytes(StandardCharsets.UTF_8), expectedPassword);
    if (!usernameMatches || !passwordMatches) {
      return AuthenticationResponse.failure();
    }
    return AuthenticationResponse.success(identity, List.of(ROLE_OPS));
  }

  static boolean constantTimeEquals(byte[] a, byte[] b) {
    return MessageDigest.isEqual(a, b);
  }
}
