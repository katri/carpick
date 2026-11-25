package com.example.web;

import com.example.service.ContactService;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.cookie.Cookie;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest
class HomeControllerTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Inject
    ContactService contactService;

    @Test
    void getHomeReturnsFormAndSessionCookie() {
        HttpResponse<String> response = client.toBlocking().exchange(HttpRequest.GET("/"), String.class);
        assertEquals(200, response.status().getCode());
        assertTrue(response.body().contains("Automargid"));
        assertTrue(response.getCookies().contains(SessionCookies.NAME));
    }

    @Test
    void postSavePersistsWithinSession() {
        HttpResponse<String> getResponse = client.toBlocking().exchange(HttpRequest.GET("/"), String.class);
        Cookie session = getResponse.getCookies().get(SessionCookies.NAME);

        String body = "fullName=Karl+Test&phone=555&carBrandIds=15&carBrandIds=16&validDrivingLicense=true";
        HttpRequest<?> save = HttpRequest.POST("/save", body)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .cookie(session);
        HttpResponse<String> saveResponse = client.toBlocking().exchange(save, String.class);
        assertEquals(200, saveResponse.status().getCode());
        assertTrue(saveResponse.body().contains("salvestatud"));

        HttpRequest<?> reload = HttpRequest.GET("/").cookie(session);
        HttpResponse<String> again = client.toBlocking().exchange(reload, String.class);
        assertTrue(again.body().contains("Karl Test"));
    }

    @Test
    void postWithBlankFieldsShowsValidationErrors() {
        Cookie session = client.toBlocking()
                .exchange(HttpRequest.GET("/"), String.class)
                .getCookies()
                .get(SessionCookies.NAME);

        HttpResponse<String> response = client.toBlocking().exchange(
                HttpRequest.POST("/save", "fullName=&phone=")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .cookie(session),
                String.class
        );

        assertEquals(200, response.status().getCode());
        String html = response.body();
        assertTrue(html.contains("Palun parandage väljad enne salvestamist."));
        assertTrue(html.contains("Ees- ja perekonnanimi on kohustuslik."));
        assertTrue(html.contains("Palun märgistage Jah või Ei."));
    }

    @Test
    void postWithEiAnswerPersistsAndReloads() {
        Cookie session = client.toBlocking()
                .exchange(HttpRequest.GET("/"), String.class)
                .getCookies()
                .get(SessionCookies.NAME);

        String body = "fullName=Peeter+Ei&phone=5551234&carBrandIds=15&validDrivingLicense=false";
        HttpResponse<String> saveResponse = client.toBlocking().exchange(
                HttpRequest.POST("/save", body)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .cookie(session),
                String.class
        );

        assertEquals(200, saveResponse.status().getCode());
        assertTrue(saveResponse.body().contains("salvestatud"));

        var saved = contactService.findBySession(session.getValue()).orElseThrow();
        assertEquals("Peeter Ei", saved.fullName());
        assertFalse(saved.validDrivingLicense());

        HttpResponse<String> reload = client.toBlocking().exchange(
                HttpRequest.GET("/").cookie(session),
                String.class
        );
        assertTrue(reload.body().contains("Peeter Ei"));
    }
}