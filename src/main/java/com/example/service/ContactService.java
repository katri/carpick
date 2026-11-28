package com.example.service;

import com.example.domain.ContactSubmission;
import com.example.repo.ContactSubmissionRepository;
import com.example.web.ContactForm;
import jakarta.inject.Singleton;

import java.util.Optional;

@Singleton
public class ContactService {

    private final ContactSubmissionRepository contactSubmissionRepository;

    public ContactService(ContactSubmissionRepository contactSubmissionRepository) {
        this.contactSubmissionRepository = contactSubmissionRepository;
    }

    public void create(String sessionId, ContactForm form) {
        contactSubmissionRepository.insert(
                sessionId,
                form.getFullName(),
                form.getPhone(),
                "true".equalsIgnoreCase(form.getValidDrivingLicense()),
                form.getCarBrandIds()
        );
    }

    public void update(long submissionId, String sessionId, ContactForm form) {
        contactSubmissionRepository.update(
                submissionId,
                sessionId,
                form.getFullName(),
                form.getPhone(),
                "true".equalsIgnoreCase(form.getValidDrivingLicense()),
                form.getCarBrandIds()
        );
    }

    public Optional<ContactSubmission> findLatestBySession(String sessionId) {
        return contactSubmissionRepository.findLatestBySessionId(sessionId);
    }

    public Optional<ContactSubmission> findByIdAndSession(long submissionId, String sessionId) {
        return contactSubmissionRepository.findByIdAndSessionId(submissionId, sessionId);
    }
}