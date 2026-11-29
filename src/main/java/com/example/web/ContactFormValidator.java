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

    private static final int MIN_PHONE_DIGITS = 5;
    private static final int MAX_PHONE_DIGITS = 15;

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
        } else {
            String normalized = normalizePhone(form.getPhone());
            if (!isValidNormalizedPhone(normalized)) {
                errors.put("phone", uiMessages.get("validation.phone.invalid", locale));
            } else {
                form.setPhone(normalized);
            }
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

    static String normalizePhone(String raw) {
        if (raw == null) {
            return "";
        }

        String trimmed = raw.trim();
        StringBuilder normalized = new StringBuilder(trimmed.length());

        for (int i = 0; i < trimmed.length(); i++) {
            char character = trimmed.charAt(i);
            if (Character.isDigit(character)) {
                normalized.append(character);
            } else if (character == '+' && normalized.isEmpty()) {
                normalized.append(character);
            } else if (isIgnorableSeparator(character)) {
                continue;
            } else {
                return null;
            }
        }

        return normalized.toString();
    }

    private static boolean isIgnorableSeparator(char character) {
        return character == ' '
                || character == '-'
                || character == '('
                || character == ')'
                || character == '.';
    }

    private static boolean isValidNormalizedPhone(String normalized) {
        if (normalized == null || normalized.isEmpty()) {
            return false;
        }

        String digits;
        if (normalized.charAt(0) == '+') {
            if (normalized.length() == 1) {
                return false;
            }
            digits = normalized.substring(1);
        } else {
            digits = normalized;
        }

        if (digits.length() < MIN_PHONE_DIGITS || digits.length() > MAX_PHONE_DIGITS) {
            return false;
        }

        for (int i = 0; i < digits.length(); i++) {
            if (!Character.isDigit(digits.charAt(i))) {
                return false;
            }
        }

        return true;
    }
}