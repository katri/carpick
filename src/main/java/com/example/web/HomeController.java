package com.example.web;

import com.example.SubmissionNotFoundException;
import com.example.audit.SubmissionAuditLog;
import com.example.domain.CarBrand;
import com.example.domain.ContactSubmission;
import com.example.service.CarBrandService;
import com.example.service.ContactService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.CookieValue;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.serde.annotation.SerdeImport;
import io.micronaut.views.ModelAndView;
import io.micronaut.views.View;
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@SerdeImport(ContactForm.class)
@Controller
public class HomeController {

  private final CarBrandService carBrandService;
  private final ContactService contactService;
  private final ContactFormValidator contactFormValidator;
  private final FlashCookies flashCookies;
  private final SessionCookies sessionCookies;
  private final UiMessages uiMessages;
  private final LocaleCookies localeCookies;
  private final SubmissionAuditLog submissionAuditLog;
  private final CsrfTokens csrfTokens;

  public HomeController(
      CarBrandService carBrandService,
      ContactService contactService,
      ContactFormValidator contactFormValidator,
      FlashCookies flashCookies,
      SessionCookies sessionCookies,
      UiMessages uiMessages,
      LocaleCookies localeCookies,
      SubmissionAuditLog submissionAuditLog,
      CsrfTokens csrfTokens) {
    this.carBrandService = carBrandService;
    this.contactService = contactService;
    this.contactFormValidator = contactFormValidator;
    this.flashCookies = flashCookies;
    this.sessionCookies = sessionCookies;
    this.uiMessages = uiMessages;
    this.localeCookies = localeCookies;
    this.submissionAuditLog = submissionAuditLog;
    this.csrfTokens = csrfTokens;
  }

  @Get("/")
  @View("home")
  public HttpResponse<Map<String, Object>> home(
      @CookieValue(LocaleCookies.NAME) Optional<String> langCookie,
      @CookieValue(SessionCookies.NAME) Optional<String> sessionCookie,
      @CookieValue(FlashCookies.NAME) Optional<String> flashCookie) {
    Locale locale = requestLocale(langCookie);
    String sessionId = sessionCookies.resolveOrCreate(sessionCookie);
    ContactForm form = new ContactForm();
    List<CarBrand> carBrands = carBrandService.listNestedBrands(locale);
    Map<String, Object> model = buildPageModel(form, carBrands, locale, sessionId);
    flashCookies
        .resolveFlashCode(flashCookie)
        .map(flashCookies::flashMessageKey)
        .map(key -> uiMessages.get(key, locale))
        .ifPresent(message -> model.put("successMessage", message));
    MutableHttpResponse<Map<String, Object>> response = HttpResponse.ok(model);
    response.cookie(sessionCookies.sessionCookie(sessionId));
    response.cookie(flashCookies.clear());
    applyDefaultLanguageCookie(response, langCookie);
    return response;
  }

  @Post(value = "/edit-latest", consumes = MediaType.APPLICATION_FORM_URLENCODED)
  @View("home")
  public HttpResponse<?> editLatest(
      @CookieValue(LocaleCookies.NAME) Optional<String> langCookie,
      @CookieValue(SessionCookies.NAME) Optional<String> sessionCookie,
      @Body ContactForm form) {
    Locale locale = requestLocale(langCookie);
    String sessionId = sessionCookies.resolveOrCreate(sessionCookie);
    List<CarBrand> carBrands = carBrandService.listNestedBrands(locale);
    if (!csrfTokens.isValid(sessionId, form != null ? form.getCsrfToken() : null)) {
      return csrfFailedResponse(sessionId, carBrands, locale, langCookie);
    }
    Optional<ContactSubmission> latest = contactService.findLatestBySession(sessionId);
    ContactForm pageForm = new ContactForm();
    Map<String, Object> model = buildPageModel(pageForm, carBrands, locale, sessionId);

    latest.ifPresentOrElse(
        submission -> {
          contactFormValidator.applyToForm(pageForm, submission);
          model.put("form", pageForm);
          model.put("infoMessage", uiMessages.get("info.editMode", locale));
        },
        () -> model.put("errorSummary", uiMessages.get("error.summary.editNotFound", locale)));

    MutableHttpResponse<Map<String, Object>> response = HttpResponse.ok(model);
    response.cookie(sessionCookies.sessionCookie(sessionId));
    applyDefaultLanguageCookie(response, langCookie);
    return response;
  }

  @Post(value = "/save", consumes = MediaType.APPLICATION_FORM_URLENCODED)
  public HttpResponse<?> save(
      @CookieValue(LocaleCookies.NAME) Optional<String> langCookie,
      @Body ContactForm form,
      @CookieValue(SessionCookies.NAME) Optional<String> sessionCookie) {
    Locale locale = requestLocale(langCookie);
    String sessionId = sessionCookies.resolveOrCreate(sessionCookie);
    List<CarBrand> carBrands = carBrandService.listNestedBrands(locale);
    if (!csrfTokens.isValid(sessionId, form.getCsrfToken())) {
      return csrfFailedResponse(sessionId, carBrands, locale, langCookie);
    }
    Map<String, String> errors =
        contactFormValidator.validate(form, carBrandService.knownIds(), locale);

    if (!errors.isEmpty()) {
      submissionAuditLog.submissionValidationFailed(
          Optional.ofNullable(form.resolvedSubmissionId()), errors.keySet());
      return validationFailedResponse(sessionId, form, carBrands, errors, locale, langCookie);
    }

    Long submissionId = form.resolvedSubmissionId();
    try {
      if (submissionId == null) {
        contactService.create(sessionId, form);
      } else {
        contactService.update(submissionId, sessionId, form);
      }
      return saveSucceededRedirect(sessionId);
    } catch (SubmissionNotFoundException e) {
      Map<String, Object> model = buildPageModel(form, carBrands, locale, sessionId);
      model.put("errorSummary", uiMessages.get("error.summary.updateFailed", locale));
      return homeHtmlResponse(sessionId, model, langCookie);
    }
  }

  private HttpResponse<?> validationFailedResponse(
      String sessionId,
      ContactForm form,
      List<CarBrand> carBrands,
      Map<String, String> errors,
      Locale locale,
      Optional<String> langCookie) {
    Map<String, Object> model = buildPageModel(form, carBrands, locale, sessionId);
    model.put("errors", errors);
    model.put("errorSummary", uiMessages.get("error.summary.validation", locale));
    return homeHtmlResponse(sessionId, model, langCookie);
  }

  private HttpResponse<?> csrfFailedResponse(
      String sessionId, List<CarBrand> carBrands, Locale locale, Optional<String> langCookie) {
    ContactForm form = new ContactForm();
    Map<String, Object> model = buildPageModel(form, carBrands, locale, sessionId);
    model.put("errorSummary", uiMessages.get("error.summary.csrf", locale));
    MutableHttpResponse<?> response = HttpResponse.ok(new ModelAndView<>("home", model));
    response.status(HttpStatus.FORBIDDEN);
    response.cookie(sessionCookies.sessionCookie(sessionId));
    applyDefaultLanguageCookie(response, langCookie);
    return response;
  }

  private HttpResponse<?> homeHtmlResponse(
      String sessionId, Map<String, Object> model, Optional<String> langCookie) {
    MutableHttpResponse<?> response = HttpResponse.ok(new ModelAndView<>("home", model));
    response.cookie(sessionCookies.sessionCookie(sessionId));
    applyDefaultLanguageCookie(response, langCookie);
    return response;
  }

  private HttpResponse<?> saveSucceededRedirect(String sessionId) {
    return HttpResponse.seeOther(URI.create("/"))
        .cookie(sessionCookies.sessionCookie(sessionId))
        .cookie(flashCookies.saveSuccess());
  }

  private Locale requestLocale(Optional<String> langCookie) {
    return localeCookies
        .normalize(langCookie)
        .map(localeCookies::toLocale)
        .orElseGet(localeCookies::defaultLocale);
  }

  private void applyDefaultLanguageCookie(
      MutableHttpResponse<?> response, Optional<String> langCookie) {
    if (localeCookies.normalize(langCookie).isEmpty()) {
      response.cookie(localeCookies.languageCookie(LocaleCookies.DEFAULT_LANG));
    }
  }

  private Map<String, Object> buildPageModel(
      ContactForm form, List<CarBrand> carBrands, Locale locale, String sessionId) {
    Map<String, Object> model = new HashMap<>();
    model.put("form", form);
    model.put("carBrands", carBrands);
    model.put("currentLang", localeCookies.currentLangCode(Optional.of(locale.getLanguage())));
    model.put("csrfToken", csrfTokens.tokenFor(sessionId));
    return model;
  }
}
