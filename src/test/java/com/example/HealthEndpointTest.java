package com.example;

import io.micronaut.context.annotation.Property;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest
@Property(name = "endpoints.health.sensitive", value = "false")
@Property(name = "endpoints.health.details-visible", value = "ANONYMOUS")
class HealthEndpointTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Test
    void healthIsUpAndReportsJdbcDataSource() {
        HttpResponse<String> response = client.toBlocking().exchange(
                HttpRequest.GET("/health").accept(MediaType.APPLICATION_JSON_TYPE),
                String.class
        );

        assertEquals(200, response.status().getCode());
        String body = response.body();
        assertNotNull(body);
        assertTrue(body.contains("\"status\":\"UP\""), () -> "unexpected health body: " + body);
        assertTrue(body.contains("\"jdbc\""), () -> "expected JDBC health indicator: " + body);
        assertTrue(body.contains("\"database\""), () -> "expected JDBC database details: " + body);
    }
}