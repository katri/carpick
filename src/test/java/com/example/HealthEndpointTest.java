package com.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.micronaut.context.annotation.Property;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

@MicronautTest
class HealthEndpointTest {

  private static final String OPS_USER = "ops-test";
  private static final String OPS_PASSWORD = "ops-test-password-used-only-in-unit-tests";

  @Inject
  @Client("/")
  HttpClient client;

  @Test
  void healthAnonymousShowsAggregateStatusOnly() {
    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.GET("/health").accept(MediaType.APPLICATION_JSON_TYPE), String.class);

    assertEquals(200, response.status().getCode());
    String body = response.body();
    assertNotNull(body);
    assertTrue(body.contains("\"status\":\"UP\""), () -> "unexpected health body: " + body);
    assertFalse(
        body.contains("\"jdbc\""), () -> "anonymous health must not expose JDBC details: " + body);
  }

  @Test
  void healthOpsBasicAuthShowsJdbcDetails() {
    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.GET("/health")
                    .accept(MediaType.APPLICATION_JSON_TYPE)
                    .basicAuth(OPS_USER, OPS_PASSWORD),
                String.class);

    assertEquals(200, response.status().getCode());
    String body = response.body();
    assertNotNull(body);
    assertTrue(body.contains("\"status\":\"UP\""), () -> "unexpected health body: " + body);
    assertTrue(body.contains("\"jdbc\""), () -> "expected JDBC health indicator: " + body);
    assertTrue(body.contains("\"database\""), () -> "expected JDBC database details: " + body);
  }

  @Test
  void healthInvalidOpsBasicAuthDoesNotExposeJdbcDetails() {
    try {
      HttpResponse<String> response =
          client
              .toBlocking()
              .exchange(
                  HttpRequest.GET("/health")
                      .accept(MediaType.APPLICATION_JSON_TYPE)
                      .basicAuth(OPS_USER, "wrong-password"),
                  String.class);
      assertFalse(
          response.body().contains("\"jdbc\""),
          () -> "invalid ops credentials must not yield JDBC details: " + response.body());
    } catch (HttpClientResponseException unauthorized) {
      assertEquals(401, unauthorized.getStatus().getCode());
    }
  }

  @Test
  @Property(name = "endpoints.health.details-visible", value = "ANONYMOUS")
  void healthReportsJdbcWhenDetailsMisconfiguredAsAnonymous() {
    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.GET("/health").accept(MediaType.APPLICATION_JSON_TYPE), String.class);

    assertEquals(200, response.status().getCode());
    String body = response.body();
    assertNotNull(body);
    assertTrue(body.contains("\"jdbc\""), () -> "expected JDBC health indicator: " + body);
  }
}
