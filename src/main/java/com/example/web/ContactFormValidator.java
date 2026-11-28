package com.example.web;

import com.example.domain.ContactSubmission;
import jakarta.inject.Singleton;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Singleton
public class ContactFormValidator {

    private final UiMessages uiMessages;

    public ContactFormValidator(UiMessages uiMessages) {
        this.uiMessages = uiMessages;
    }

    public Map<String, String> validate(ContactForm form, Set<Long> validBrandIds, Locale locale) {
        Map<String, String> errors = new LinkedHashMap<>();

        if (form.getFullName() == null || form.getFullName().isBlank()) {
            errors.put("fullName", uiMessages.get("validation.fullName.required", locale));
        }
        if (form.getPhone() == null || form.getPhone().isBlank()) {
            errors.put("phone", uiMessages.get("validation.phone.required", locale));
        }
        List<Long> brandIds = form.getCarBrandIds();
        if (brandIds == null || brandIds.isEmpty()) {
            errors.put("carBrandIds", uiMessages.get("validation.carBrandIds.required", locale));
        } else if (!validBrandIds.containsAll(brandIds)) {
            errors.put("carBrandIds", uiMessages.get("validation.carBrandIds.invalid", locale));
        }
        String licence = form.getValidDrivingLicense();
        if (licence == null || licence.isBlank()) {
            errors.put("validDrivingLicense", uiMessages.get("validation.drivingLicense.required", locale));
        } else if (!"true".equalsIgnoreCase(licence) && !"false".equalsIgnoreCase(licence)) {
            errors.put("validDrivingLicense", uiMessages.get("validation.drivingLicense.required", locale));
        }
        return errors;
    }

    public void applyToForm(ContactForm form, ContactSubmission submission) {
        form.setFullName(submission.fullName());
        form.setPhone(submission.phone());
        form.setValidDrivingLicense(submission.validDrivingLicense() ? "true" : "false");
        form.setCarBrandIds(submission.carBrandIds());
        form.setSubmissionId(Long.toString(submission.id()));
    }
}