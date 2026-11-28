package com.example.web;

import com.example.domain.ContactSubmission;
import com.example.service.ContactService;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.MutableHttpRequest;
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
        assertTrue(response.body().contains("name=\"fullName\""));
        assertTrue(response.body().contains("name=\"validDrivingLicense\""));
        assertTrue(response.body().contains("/webjars/bootstrap/5.3.3/css/bootstrap.min.css"));
        assertTrue(response.body().contains("Muuda viimati sisestatud andmeid"));
        assertTrue(response.body().contains("Tühista"));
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
        assertSuccessfulSaveResponse(session, saveResponse);

        HttpRequest<?> reload = HttpRequest.GET("/").cookie(session);
        HttpResponse<String> again = client.toBlocking().exchange(reload, String.class);
        assertFalse(again.body().contains("Karl Test"));
        assertEquals(
                "Karl Test",
                contactService.findLatestBySession(session.getValue()).orElseThrow().fullName()
        );
    }

    @Test
    void secondSaveInsertsAnotherRowForSameSession() {
        Cookie session = client.toBlocking()
                .exchange(HttpRequest.GET("/"), String.class)
                .getCookies()
                .get(SessionCookies.NAME);

        String first = "fullName=First&phone=1&carBrandIds=15&validDrivingLicense=true";
        client.toBlocking().exchange(
                HttpRequest.POST("/save", first)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .cookie(session),
                String.class
        );

        String second = "fullName=Second&phone=2&carBrandIds=16&validDrivingLicense=true";
        client.toBlocking().exchange(
                HttpRequest.POST("/save", second)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .cookie(session),
                String.class
        );

        assertEquals(
                "Second",
                contactService.findLatestBySession(session.getValue()).orElseThrow().fullName()
        );
    }

    @Test
    void editLatestLoadsLastSubmissionIntoForm() {
        Cookie session = client.toBlocking()
                .exchange(HttpRequest.GET("/"), String.class)
                .getCookies()
                .get(SessionCookies.NAME);

        String body = "fullName=Edit+Me&phone=555&carBrandIds=15&validDrivingLicense=true";
        client.toBlocking().exchange(
                HttpRequest.POST("/save", body)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .cookie(session),
                String.class
        );

        HttpResponse<String> editResponse = client.toBlocking().exchange(
                HttpRequest.POST("/edit-latest", "")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .cookie(session),
                String.class
        );

        assertEquals(200, editResponse.status().getCode());
        String html = editResponse.body();
        assertTrue(html.contains("Edit Me"));
        assertTrue(html.contains("Tühista"));
        assertTrue(html.contains("id=\"edit-latest-btn\""));
        assertTrue(html.contains("d-none"));
        assertTrue(html.contains("name=\"submissionId\""));
    }

    @Test
    void updateSubmissionDoesNotCreateNewRow() {
        Cookie session = client.toBlocking()
                .exchange(HttpRequest.GET("/"), String.class)
                .getCookies()
                .get(SessionCookies.NAME);

        client.toBlocking().exchange(
                HttpRequest.POST("/save", "fullName=Before&phone=1&carBrandIds=15&validDrivingLicense=true")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .cookie(session),
                String.class
        );

        long idBefore = contactService.findLatestBySession(session.getValue()).orElseThrow().id();

        client.toBlocking().exchange(
                HttpRequest.POST("/edit-latest", "")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .cookie(session),
                String.class
        );

        client.toBlocking().exchange(
                HttpRequest.POST(
                        "/save",
                        "submissionId=" + idBefore
                                + "&fullName=After&phone=2&carBrandIds=16&validDrivingLicense=false"
                )
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .cookie(session),
                String.class
        );

        ContactSubmission latest = contactService.findLatestBySession(session.getValue()).orElseThrow();
        assertEquals(idBefore, latest.id());
        assertEquals("After", latest.fullName());
        assertFalse(latest.validDrivingLicense());
    }

    @Test
    void postWithPartialFieldsKeepsEnteredValuesAndShowsRemainingErrors() {
        Cookie session = client.toBlocking()
                .exchange(HttpRequest.GET("/"), String.class)
                .getCookies()
                .get(SessionCookies.NAME);

        String body = "fullName=Karl+Test&phone=5551234&carBrandIds=15";
        HttpResponse<String> response = client.toBlocking().exchange(
                HttpRequest.POST("/save", body)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .cookie(session),
                String.class
        );

        assertEquals(200, response.status().getCode());
        String html = response.body();
        assertTrue(html.contains("Karl Test"));
        assertTrue(html.contains("5551234"));
        assertTrue(html.contains("Palun märgistage Jah või Ei."));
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
        assertTrue(html.contains("Ees- ja perekonnanimi on kohustuslikud."));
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

        assertSuccessfulSaveResponse(session, saveResponse);
        HttpResponse<String> homeAfterSave = homeHtmlAfterSave(session, saveResponse);
        assertFalse(homeAfterSave.body().contains("Peeter Ei"));

        var saved = contactService.findLatestBySession(session.getValue()).orElseThrow();
        assertEquals("Peeter Ei", saved.fullName());
        assertFalse(saved.validDrivingLicense());

        HttpResponse<String> reload = client.toBlocking().exchange(
                HttpRequest.GET("/").cookie(session),
                String.class
        );
        assertFalse(reload.body().contains("Peeter Ei"));
    }

    private void assertSuccessfulSaveResponse(Cookie session, HttpResponse<String> saveResponse) {
        assertTrue(isRedirect(saveResponse.status().getCode()), () -> "expected redirect, got " + saveResponse.status());
        assertFlashCookieOnSaveResponse(saveResponse);
        HttpResponse<String> home = client.toBlocking().exchange(
                homeAfterRedirect(session, saveResponse),
                String.class
        );
        assertTrue(home.body().contains("salvestatud"));
    }

    @Test
    void successfulSaveExposesFlashCookieOnRedirect() {
        Cookie session = client.toBlocking()
                .exchange(HttpRequest.GET("/"), String.class)
                .getCookies()
                .get(SessionCookies.NAME);

        HttpResponse<String> saveResponse = client.toBlocking().exchange(
                HttpRequest.POST("/save", "fullName=Flash&phone=1&carBrandIds=15&validDrivingLicense=true")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .cookie(session),
                String.class
        );

        assertTrue(isRedirect(saveResponse.status().getCode()));
        assertFlashCookieOnSaveResponse(saveResponse);
        HttpResponse<String> home = client.toBlocking().exchange(
                homeAfterRedirect(session, saveResponse),
                String.class
        );
        assertTrue(home.body().contains("salvestatud"));
    }

    private static void assertFlashCookieOnSaveResponse(HttpResponse<String> saveResponse) {
        assertTrue(saveResponse.getCookies().contains(FlashCookies.NAME));
        Cookie flash = saveResponse.getCookies().get(FlashCookies.NAME);
        assertEquals(FlashCookies.CODE_SAVE_SUCCESS, flash.getValue());
    }

    private HttpResponse<String> homeHtmlAfterSave(Cookie session, HttpResponse<String> saveResponse) {
        if (isRedirect(saveResponse.status().getCode())) {
            return client.toBlocking().exchange(homeAfterRedirect(session, saveResponse), String.class);
        }
        return saveResponse;
    }

    private static boolean isRedirect(int status) {
        return status == 302 || status == 303;
    }

    private static HttpRequest<?> homeAfterRedirect(Cookie session, HttpResponse<String> postResponse) {
        MutableHttpRequest<?> request = HttpRequest.GET("/");
        if (postResponse.getCookies().contains(SessionCookies.NAME)) {
            request.cookie(postResponse.getCookies().get(SessionCookies.NAME));
        } else {
            request.cookie(session);
        }
        if (postResponse.getCookies().contains(FlashCookies.NAME)) {
            Cookie flash = postResponse.getCookies().get(FlashCookies.NAME);
            if (flash.getValue() != null && !flash.getValue().isBlank()) {
                request.cookie(flash);
            }
        }
        return request;
    }
}