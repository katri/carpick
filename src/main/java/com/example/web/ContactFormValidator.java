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
    static final int MAX_FULL_NAME_LENGTH = 255;
    private static final String POSITIVE_ID_PATTERN = "[1-9][0-9]*";

    private final UiMessages uiMessages;

    public ContactFormValidator(UiMessages uiMessages) {
        this.uiMessages = uiMessages;
    }

    public Map<String, String> validate(ContactForm form, Set<Long> validBrandIds, Locale locale) {
        Map<String, String> errors = new LinkedHashMap<>();

        if (form.getFullName() == null || form.getFullName().isBlank()) {
            errors.put("fullName", uiMessages.get("validation.fullName.required", locale));
        } else if (form.getFullName().length() > MAX_FULL_NAME_LENGTH) {
            errors.put("fullName", uiMessages.get("validation.fullName.tooLong", locale));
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
        } else if (hasDuplicateBrandIds(brandIds)) {
            errors.put("carBrandIds", uiMessages.get("validation.carBrandIds.duplicate", locale));
        } else if (!validBrandIds.containsAll(brandIds)) {
            errors.put("carBrandIds", uiMessages.get("validation.carBrandIds.invalid", locale));
        }
        String submissionId = form.getSubmissionId();
        if (submissionId != null && !submissionId.isBlank() && !isValidSubmissionId(submissionId)) {
            errors.put("submissionId", uiMessages.get("validation.submissionId.invalid", locale));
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
            } else if (!isIgnorableSeparator(character)) {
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

    static boolean isValidSubmissionId(String raw) {
        return raw.trim().matches(POSITIVE_ID_PATTERN);
    }

    private static boolean hasDuplicateBrandIds(List<Long> brandIds) {
        return brandIds.stream().distinct().count() != brandIds.size();
    }
}