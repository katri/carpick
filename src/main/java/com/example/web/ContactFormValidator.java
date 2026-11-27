package com.example.web;

import com.example.domain.ContactSubmission;
import jakarta.inject.Singleton;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Singleton
public class ContactFormValidator {

    public Map<String, String> validate(ContactForm form, Set<Long> validBrandIds) {
        Map<String, String> errors = new LinkedHashMap<>();

        if (form.getFullName() == null || form.getFullName().isBlank()) {
            errors.put("fullName", "Ees- ja perekonnanimi on kohustuslikud.");
        }
        if (form.getPhone() == null || form.getPhone().isBlank()) {
            errors.put("phone", "Kontakttelefon on kohustuslik.");
        }
        List<Long> brandIds = form.getCarBrandIds();
        if (brandIds == null || brandIds.isEmpty()) {
            errors.put("carBrandIds", "Valige vähemalt üks automark.");
        } else if (!validBrandIds.containsAll(brandIds)) {
            errors.put("carBrandIds", "Valitud automargid ei ole kehtivad.");
        }
        String licence = form.getValidDrivingLicense();
        if (licence == null || licence.isBlank()) {
            errors.put("validDrivingLicense", "Palun märgistage Jah või Ei.");
        } else if (!"true".equalsIgnoreCase(licence) && !"false".equalsIgnoreCase(licence)) {
            errors.put("validDrivingLicense", "Palun märgistage Jah või Ei.");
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