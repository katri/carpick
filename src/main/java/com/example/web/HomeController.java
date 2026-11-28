package com.example.web;

import com.example.SubmissionNotFoundException;
import com.example.domain.CarBrand;
import com.example.domain.ContactSubmission;
import com.example.service.CarBrandService;
import com.example.service.ContactService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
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

    public HomeController(
            CarBrandService carBrandService,
            ContactService contactService,
            ContactFormValidator contactFormValidator,
            FlashCookies flashCookies,
            SessionCookies sessionCookies
    ) {
        this.carBrandService = carBrandService;
        this.contactService = contactService;
        this.contactFormValidator = contactFormValidator;
        this.flashCookies = flashCookies;
        this.sessionCookies = sessionCookies;
    }

    @Get("/")
    @View("home")
    public HttpResponse<Map<String, Object>> home(
            @CookieValue(SessionCookies.NAME) Optional<String> sessionCookie,
            @CookieValue(FlashCookies.NAME) Optional<String> flashCookie
    ) {
        String sessionId = sessionCookies.resolveOrCreate(sessionCookie);
        ContactForm form = new ContactForm();
        List<CarBrand> carBrands = carBrandService.listNestedBrands();
        Map<String, Object> model = buildPageModel(form, carBrands);
        flashCookies.resolveSuccessMessage(flashCookie)
                .ifPresent(message -> model.put("successMessage", message));
        return HttpResponse.ok(model)
                .cookie(sessionCookies.sessionCookie(sessionId))
                .cookie(flashCookies.clear());
    }

    @Post(value = "/edit-latest", consumes = MediaType.APPLICATION_FORM_URLENCODED)
    @View("home")
    public HttpResponse<Map<String, Object>> editLatest(
            @CookieValue(SessionCookies.NAME) Optional<String> sessionCookie
    ) {
        String sessionId = sessionCookies.resolveOrCreate(sessionCookie);
        List<CarBrand> carBrands = carBrandService.listNestedBrands();
        Optional<ContactSubmission> latest = contactService.findLatestBySession(sessionId);
        ContactForm form = new ContactForm();
        Map<String, Object> model = buildPageModel(form, carBrands);

        latest.ifPresentOrElse(
                submission -> {
                    contactFormValidator.applyToForm(form, submission);
                    model.put("form", form);
                    model.put(
                            "infoMessage",
                            "Muudate viimati sisestatud andmeid. Salvesta muudatused või tühista."
                    );
                },
                () -> model.put(
                        "errorSummary",
                        "Viimaseid andmeid ei leitud. Palun esitage uued andmeid."
                )
        );

        return HttpResponse.ok(model).cookie(sessionCookies.sessionCookie(sessionId));
    }

    @Post(value = "/save", consumes = MediaType.APPLICATION_FORM_URLENCODED)
    public HttpResponse<?> save(
            @Body ContactForm form,
            @CookieValue(SessionCookies.NAME) Optional<String> sessionCookie
    ) {
        String sessionId = sessionCookies.resolveOrCreate(sessionCookie);
        List<CarBrand> carBrands = carBrandService.listNestedBrands();
        Map<String, String> errors = contactFormValidator.validate(form, carBrandService.knownIds());

        if (!errors.isEmpty()) {
            return validationFailedResponse(sessionId, form, carBrands, errors);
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
            Map<String, Object> model = buildPageModel(form, carBrands);
            model.put("errorSummary", "Esitatud andmeid ei õnnestunud uuendada.");
            return homeHtmlResponse(sessionId, model);
        }
    }

    private HttpResponse<?> validationFailedResponse(
            String sessionId,
            ContactForm form,
            List<CarBrand> carBrands,
            Map<String, String> errors
    ) {
        Map<String, Object> model = buildPageModel(form, carBrands);
        model.put("errors", errors);
        model.put("errorSummary", "Palun parandage väljad enne salvestamist.");
        return homeHtmlResponse(sessionId, model);
    }

    private HttpResponse<?> homeHtmlResponse(String sessionId, Map<String, Object> model) {
        return HttpResponse.ok(new ModelAndView<>("home", model))
                .cookie(sessionCookies.sessionCookie(sessionId));
    }

    private HttpResponse<?> saveSucceededRedirect(String sessionId) {
        return HttpResponse.seeOther(URI.create("/"))
                .cookie(sessionCookies.sessionCookie(sessionId))
                .cookie(flashCookies.saveSuccess());
    }

    private static Map<String, Object> buildPageModel(ContactForm form, List<CarBrand> carBrands) {
        Map<String, Object> model = new HashMap<>();
        model.put("form", form);
        model.put("carBrands", carBrands);
        return model;
    }
}