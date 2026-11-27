package com.example.web;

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
import io.micronaut.views.View;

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

    public HomeController(
            CarBrandService carBrandService,
            ContactService contactService,
            ContactFormValidator contactFormValidator
    ) {
        this.carBrandService = carBrandService;
        this.contactService = contactService;
        this.contactFormValidator = contactFormValidator;
    }

    @Get("/")
    @View("home")
    public HttpResponse<Map<String, Object>> home(
            @CookieValue(SessionCookies.NAME) Optional<String> sessionCookie
    ) {
        String sessionId = SessionCookies.resolveOrCreate(sessionCookie);
        ContactForm form = new ContactForm();
        List<CarBrand> carBrands = carBrandService.listNestedBrands();
        return HttpResponse.ok(buildPageModel(form, carBrands))
                .cookie(SessionCookies.sessionCookie(sessionId));
    }

    @Post(value = "/edit-latest", consumes = MediaType.APPLICATION_FORM_URLENCODED)
    @View("home")
    public HttpResponse<Map<String, Object>> editLatest(
            @CookieValue(SessionCookies.NAME) Optional<String> sessionCookie
    ) {
        String sessionId = SessionCookies.resolveOrCreate(sessionCookie);
        List<CarBrand> carBrands = carBrandService.listNestedBrands();
        Optional<ContactSubmission> latest = contactService.findLatestBySession(sessionId);
        ContactForm form = new ContactForm();
        Map<String, Object> model = buildPageModel(form, carBrands);

        if (latest.isEmpty()) {
            model.put("errorSummary", "Viimaseid andmeid ei leitud. Palun esitage uued andmeid.");
        } else {
            contactFormValidator.applyToForm(form, latest.get());
            model.put("form", form);
            model.put("infoMessage", "Muudate viimati sisestatud andmeid. Salvesta muudatused või tühista.");
        }

        return HttpResponse.ok(model).cookie(SessionCookies.sessionCookie(sessionId));
    }

    @Post(value = "/save", consumes = MediaType.APPLICATION_FORM_URLENCODED)
    @View("home")
    public HttpResponse<Map<String, Object>> save(
            @Body ContactForm form,
            @CookieValue(SessionCookies.NAME) Optional<String> sessionCookie
    ) {
        String sessionId = SessionCookies.resolveOrCreate(sessionCookie);
        List<CarBrand> carBrands = carBrandService.listNestedBrands();
        Map<String, String> errors = contactFormValidator.validate(form, carBrandService.knownIds());

        if (!errors.isEmpty()) {
            Map<String, Object> model = buildPageModel(form, carBrands);
            model.put("errors", errors);
            model.put("errorSummary", "Palun parandage väljad enne salvestamist.");
            return HttpResponse.ok(model).cookie(SessionCookies.sessionCookie(sessionId));
        }

        Long submissionId = form.resolvedSubmissionId();
        if (submissionId == null) {
            contactService.create(sessionId, form);
        } else {
            contactService.update(submissionId, sessionId, form);
        }

        Map<String, Object> model = buildPageModel(new ContactForm(), carBrands);
        model.put("successMessage", "Andmed on salvestatud.");
        return HttpResponse.ok(model).cookie(SessionCookies.sessionCookie(sessionId));
    }

    private static Map<String, Object> buildPageModel(ContactForm form, List<CarBrand> carBrands) {
        Map<String, Object> model = new HashMap<>();
        model.put("form", form);
        model.put("carBrands", carBrands);
        return model;
    }
}