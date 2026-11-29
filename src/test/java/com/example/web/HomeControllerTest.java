package com.example.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.domain.ContactSubmission;
import com.example.service.ContactService;
import io.micronaut.context.ApplicationContext;
import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.MutableHttpRequest;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.cookie.Cookie;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import java.util.Optional;
import org.junit.jupiter.api.Test;

@MicronautTest
class HomeControllerTest {

  @Inject
  @Client("/")
  HttpClient client;

  @Inject ContactService contactService;

  @Inject ApplicationContext applicationContext;

  @Test
  void getHomeInEnglishWhenLanguageCookieSet() {
    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.GET("/").cookie(Cookie.of(LocaleCookies.NAME, "en")), String.class);
    assertEquals(200, response.status().getCode());
    assertTrue(response.body().contains("Car brands"));
    assertTrue(response.body().contains("First and last name"));
    assertTrue(response.body().contains("3 series"));
  }

  @Test
  void estonianCookieWinsOverAcceptLanguageHeader() {
    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.GET("/")
                    .cookie(Cookie.of(LocaleCookies.NAME, "et"))
                    .header(HttpHeaders.ACCEPT_LANGUAGE, "en"),
                String.class);
    assertEquals(200, response.status().getCode());
    assertTrue(response.body().contains("Automargid"));
    assertTrue(response.body().contains("CarPick"));
    assertFalse(response.body().contains("First and last name"));
  }

  @Test
  void localeSwitchFromEnglishBackToEstonian() {
    HttpResponse<String> switchToEn =
        client.toBlocking().exchange(HttpRequest.GET("/locale?lang=en&redirect=/"), String.class);
    assertTrue(switchToEn.status().getCode() == 302 || switchToEn.status().getCode() == 303);
    Cookie lang = switchToEn.getCookies().get(LocaleCookies.NAME);

    HttpResponse<String> englishHome =
        client.toBlocking().exchange(HttpRequest.GET("/").cookie(lang), String.class);
    assertTrue(englishHome.body().contains("Car brands"));

    HttpResponse<String> switchToEt =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/locale?lang=et&redirect=/").cookie(lang), String.class);
    Cookie estonian = switchToEt.getCookies().get(LocaleCookies.NAME);

    HttpResponse<String> estonianHome =
        client
            .toBlocking()
            .exchange(
                HttpRequest.GET("/").cookie(estonian).header(HttpHeaders.ACCEPT_LANGUAGE, "en"),
                String.class);
    assertTrue(estonianHome.body().contains("Automargid"));
    assertTrue(estonianHome.body().contains("3 seeria"));
  }

  @Test
  void editLatestWithoutPriorSubmissionShowsError() {
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    HttpResponse<String> editResponse =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST("/edit-latest", "")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .cookie(session),
                String.class);

    assertEquals(200, editResponse.status().getCode());
    assertTrue(editResponse.body().contains("Viimaseid andmeid ei leitud"));
  }

  @Test
  void saveWithStaleSubmissionIdShowsUpdateError() {
    Cookie sessionA =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    client
        .toBlocking()
        .exchange(
            HttpRequest.POST(
                    "/save", "fullName=A&phone=5551001&carBrandIds=15&validDrivingLicense=true")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .cookie(sessionA),
            String.class);
    long id = contactService.findLatestBySession(sessionId(sessionA)).orElseThrow().id();

    Cookie sessionB =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST(
                        "/save",
                        "submissionId="
                            + id
                            + "&fullName=Hacker&phone=5551009&carBrandIds=15&validDrivingLicense=true")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .cookie(sessionB),
                String.class);

    assertEquals(200, response.status().getCode());
    assertTrue(response.body().contains("ei õnnestunud uuendada"));
  }

  @Test
  void getHomeReturnsFormAndSessionCookie() {
    HttpResponse<String> response =
        client.toBlocking().exchange(HttpRequest.GET("/"), String.class);
    assertEquals(200, response.status().getCode());
    assertTrue(response.body().contains("Automargid"));
    assertTrue(response.body().contains("name=\"fullName\""));
    assertTrue(response.body().contains("name=\"validDrivingLicense\""));
    assertTrue(response.body().contains("/webjars/bootstrap/5.3.3/css/bootstrap.min.css"));
    assertTrue(response.body().contains("Muuda viimati sisestatud andmeid"));
    assertTrue(response.body().contains("Tühista"));
    assertTrue(response.getCookies().contains(SessionCookies.NAME));
    assertTrue(response.getCookies().contains(LocaleCookies.NAME));
    assertEquals("et", response.getCookies().get(LocaleCookies.NAME).getValue());
  }

  @Test
  void postSavePersistsWithinSession() {
    HttpResponse<String> getResponse =
        client.toBlocking().exchange(HttpRequest.GET("/"), String.class);
    Cookie session = getResponse.getCookies().get(SessionCookies.NAME);

    String body =
        "fullName=Karl+Test&phone=5551234&carBrandIds=15&carBrandIds=16&validDrivingLicense=true";
    HttpRequest<?> save =
        HttpRequest.POST("/save", body)
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .cookie(session);
    HttpResponse<String> saveResponse = client.toBlocking().exchange(save, String.class);
    assertSuccessfulSaveResponse(session, saveResponse);

    HttpRequest<?> reload = HttpRequest.GET("/").cookie(session);
    HttpResponse<String> again = client.toBlocking().exchange(reload, String.class);
    assertFalse(again.body().contains("Karl Test"));
    assertEquals(
        "Karl Test",
        contactService.findLatestBySession(sessionId(session)).orElseThrow().fullName());
  }

  @Test
  void secondSaveInsertsAnotherRowForSameSession() {
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    String first = "fullName=First&phone=5551001&carBrandIds=15&validDrivingLicense=true";
    client
        .toBlocking()
        .exchange(
            HttpRequest.POST("/save", first)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .cookie(session),
            String.class);

    String second = "fullName=Second&phone=5552002&carBrandIds=16&validDrivingLicense=true";
    client
        .toBlocking()
        .exchange(
            HttpRequest.POST("/save", second)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .cookie(session),
            String.class);

    assertEquals(
        "Second", contactService.findLatestBySession(sessionId(session)).orElseThrow().fullName());
  }

  @Test
  void editLatestLoadsLastSubmissionIntoForm() {
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    String body = "fullName=Edit+Me&phone=5550100&carBrandIds=15&validDrivingLicense=true";
    client
        .toBlocking()
        .exchange(
            HttpRequest.POST("/save", body)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .cookie(session),
            String.class);

    HttpResponse<String> editResponse =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST("/edit-latest", "")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .cookie(session),
                String.class);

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
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    client
        .toBlocking()
        .exchange(
            HttpRequest.POST(
                    "/save",
                    "fullName=Before&phone=5553001&carBrandIds=15&validDrivingLicense=true")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .cookie(session),
            String.class);

    long idBefore = contactService.findLatestBySession(sessionId(session)).orElseThrow().id();

    client
        .toBlocking()
        .exchange(
            HttpRequest.POST("/edit-latest", "")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .cookie(session),
            String.class);

    client
        .toBlocking()
        .exchange(
            HttpRequest.POST(
                    "/save",
                    "submissionId="
                        + idBefore
                        + "&fullName=After&phone=5554002&carBrandIds=16&validDrivingLicense=false")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .cookie(session),
            String.class);

    ContactSubmission latest = contactService.findLatestBySession(sessionId(session)).orElseThrow();
    assertEquals(idBefore, latest.id());
    assertEquals("After", latest.fullName());
    assertFalse(latest.validDrivingLicense());
  }

  @Test
  void postWithPartialFieldsKeepsEnteredValuesAndShowsRemainingErrors() {
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    String body = "fullName=Karl+Test&phone=5551234&carBrandIds=15";
    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST("/save", body)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .cookie(session),
                String.class);

    assertEquals(200, response.status().getCode());
    String html = response.body();
    assertTrue(html.contains("Karl Test"));
    assertTrue(html.contains("5551234"));
    assertTrue(html.contains("Palun märgistage Jah või Ei."));
  }

  @Test
  void postWithBlankFieldsShowsValidationErrors() {
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST("/save", "fullName=&phone=")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .cookie(session),
                String.class);

    assertEquals(200, response.status().getCode());
    String html = response.body();
    assertTrue(html.contains("Palun parandage väljad enne salvestamist."));
    assertTrue(html.contains("Ees- ja perekonnanimi on kohustuslikud."));
    assertTrue(html.contains("Palun märgistage Jah või Ei."));
  }

  @Test
  void postWithInvalidSubmissionIdShowsValidationError() {
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST(
                        "/save",
                        "submissionId=abc&fullName=Karl+Test&phone=5551234&carBrandIds=15&validDrivingLicense=true")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .cookie(session),
                String.class);

    assertEquals(200, response.status().getCode());
    assertTrue(response.body().contains("Esitatud andmete viide ei ole kehtiv."));
  }

  @Test
  void postWithOversizedSubmissionIdShowsValidationError() {
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST(
                        "/save",
                        "submissionId=999999999999999999999999999999&fullName=Karl+Test&phone=5551234&carBrandIds=15&validDrivingLicense=true")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .cookie(session),
                String.class);

    assertEquals(200, response.status().getCode());
    assertTrue(response.body().contains("Esitatud andmete viide ei ole kehtiv."));
    assertFalse(response.body().contains("Andmed on salvestatud."));
  }

  @Test
  void postWithDuplicateCarBrandIdsShowsValidationError() {
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST(
                        "/save",
                        "fullName=Karl+Test&phone=5551234&carBrandIds=15&carBrandIds=15&validDrivingLicense=true")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .cookie(session),
                String.class);

    assertEquals(200, response.status().getCode());
    assertTrue(response.body().contains("Iga automarki saab validida ainult üks kord."));
  }

  @Test
  void postWithInvalidPhoneShowsValidationError() {
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    HttpResponse<String> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST(
                        "/save",
                        "fullName=Karl+Test&phone=123&carBrandIds=15&validDrivingLicense=true")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .cookie(session),
                String.class);

    assertEquals(200, response.status().getCode());
    assertTrue(response.body().contains("kehtiv telefoninumber"));
  }

  @Test
  void postWithEiAnswerPersistsAndReloads() {
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    String body = "fullName=Peeter+Ei&phone=5551234&carBrandIds=15&validDrivingLicense=false";
    HttpResponse<String> saveResponse =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST("/save", body)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .cookie(session),
                String.class);

    assertSuccessfulSaveResponse(session, saveResponse);
    HttpResponse<String> homeAfterSave = homeHtmlAfterSave(session, saveResponse);
    assertFalse(homeAfterSave.body().contains("Peeter Ei"));

    var saved = contactService.findLatestBySession(sessionId(session)).orElseThrow();
    assertEquals("Peeter Ei", saved.fullName());
    assertFalse(saved.validDrivingLicense());

    HttpResponse<String> reload =
        client.toBlocking().exchange(HttpRequest.GET("/").cookie(session), String.class);
    assertFalse(reload.body().contains("Peeter Ei"));
  }

  private String sessionId(Cookie cookie) {
    return applicationContext
        .getBean(SessionCookies.class)
        .resolveOrCreate(Optional.of(cookie.getValue()));
  }

  private void assertSuccessfulSaveResponse(Cookie session, HttpResponse<String> saveResponse) {
    assertTrue(
        isRedirect(saveResponse.status().getCode()),
        () -> "expected redirect, got " + saveResponse.status());
    assertFlashCookieOnSaveResponse(saveResponse);
    HttpResponse<String> home =
        client.toBlocking().exchange(homeAfterRedirect(session, saveResponse), String.class);
    assertTrue(home.body().contains("salvestatud"));
  }

  @Test
  void successfulSaveExposesFlashCookieOnRedirect() {
    Cookie session =
        client
            .toBlocking()
            .exchange(HttpRequest.GET("/"), String.class)
            .getCookies()
            .get(SessionCookies.NAME);

    HttpResponse<String> saveResponse =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST(
                        "/save",
                        "fullName=Flash&phone=5555001&carBrandIds=15&validDrivingLicense=true")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .cookie(session),
                String.class);

    assertTrue(isRedirect(saveResponse.status().getCode()));
    assertFlashCookieOnSaveResponse(saveResponse);
    HttpResponse<String> home =
        client.toBlocking().exchange(homeAfterRedirect(session, saveResponse), String.class);
    assertTrue(home.body().contains("salvestatud"));
  }

  private static void assertFlashCookieOnSaveResponse(HttpResponse<String> saveResponse) {
    assertTrue(saveResponse.getCookies().contains(FlashCookies.NAME));
    Cookie flash = saveResponse.getCookies().get(FlashCookies.NAME);
    assertEquals(FlashCookies.CODE_SAVE_SUCCESS, flash.getValue());
  }

  private HttpResponse<String> homeHtmlAfterSave(
      Cookie session, HttpResponse<String> saveResponse) {
    if (isRedirect(saveResponse.status().getCode())) {
      return client.toBlocking().exchange(homeAfterRedirect(session, saveResponse), String.class);
    }
    return saveResponse;
  }

  private static boolean isRedirect(int status) {
    return status == 302 || status == 303;
  }

  private static HttpRequest<?> homeAfterRedirect(
      Cookie session, HttpResponse<String> postResponse) {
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
