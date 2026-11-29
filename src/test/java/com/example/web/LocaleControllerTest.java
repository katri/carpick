package com.example.web;

import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest
class LocaleControllerTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Test
    void invalidLanguageRedirectsHomeWithEstonianCookie() {
        HttpResponse<String> response = client.toBlocking().exchange(
                HttpRequest.GET("/locale?lang=de"),
                String.class
        );
        assertTrue(response.status().getCode() == 302 || response.status().getCode() == 303);
        assertTrue(response.getCookies().contains(LocaleCookies.NAME));
        assertEquals("et", response.getCookies().get(LocaleCookies.NAME).getValue());
    }

    @Test
    void rejectsAbsoluteRedirectUrl() {
        HttpResponse<String> response = client.toBlocking().exchange(
                HttpRequest.GET("/locale?lang=en&redirect=http://evil.example"),
                String.class
        );
        assertTrue(response.status().getCode() == 302 || response.status().getCode() == 303);
        assertEquals("/", response.getHeaders().get(HttpHeaders.LOCATION));
        assertEquals("en", response.getCookies().get(LocaleCookies.NAME).getValue());
    }

    @Test
    void rejectsSchemeRelativeRedirect() {
        HttpResponse<String> response = client.toBlocking().exchange(
                HttpRequest.GET("/locale?lang=en&redirect=%2F%2Fevil.example"),
                String.class
        );
        assertTrue(response.status().getCode() == 302 || response.status().getCode() == 303);
        assertEquals("/", response.getHeaders().get(HttpHeaders.LOCATION));
        assertEquals("en", response.getCookies().get(LocaleCookies.NAME).getValue());
    }

    @Test
    void allowsSafePathRedirect() {
        HttpResponse<String> response = client.toBlocking().exchange(
                HttpRequest.GET("/locale?lang=et&redirect=/"),
                String.class
        );
        assertTrue(response.status().getCode() == 302 || response.status().getCode() == 303);
        assertEquals("/", response.getHeaders().get(HttpHeaders.LOCATION));
        assertEquals("et", response.getCookies().get(LocaleCookies.NAME).getValue());
    }
}