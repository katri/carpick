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

    public void save(String sessionId, ContactForm form) {
        contactSubmissionRepository.save(
                sessionId,
                form.getFullName(),
                form.getPhone(),
                "true".equalsIgnoreCase(form.getValidDrivingLicense()),
                form.getCarBrandIds()
        );
    }

    public Optional<ContactSubmission> findBySession(String sessionId) {
        return contactSubmissionRepository.findBySessionId(sessionId);
    }
}