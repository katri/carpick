package com.example.service;

import com.example.audit.SubmissionAuditLog;
import com.example.domain.ContactSubmission;
import com.example.repo.ContactSubmissionRepository;
import com.example.web.ContactForm;
import jakarta.inject.Singleton;
import java.util.Optional;

@Singleton
public class ContactService {

  private final ContactSubmissionRepository contactSubmissionRepository;
  private final SubmissionAuditLog submissionAuditLog;

  public ContactService(
      ContactSubmissionRepository contactSubmissionRepository,
      SubmissionAuditLog submissionAuditLog) {
    this.contactSubmissionRepository = contactSubmissionRepository;
    this.submissionAuditLog = submissionAuditLog;
  }

  public long create(String sessionId, ContactForm form) {
    long submissionId =
        contactSubmissionRepository.insert(
            sessionId,
            form.getFullName(),
            form.getPhone(),
            "true".equalsIgnoreCase(form.getValidDrivingLicense()),
            form.getCarBrandIds());
    submissionAuditLog.submissionCreated(submissionId);
    return submissionId;
  }

  public void update(long submissionId, String sessionId, ContactForm form) {
    contactSubmissionRepository.update(
        submissionId,
        sessionId,
        form.getFullName(),
        form.getPhone(),
        "true".equalsIgnoreCase(form.getValidDrivingLicense()),
        form.getCarBrandIds());
    submissionAuditLog.submissionUpdated(submissionId);
  }

  public Optional<ContactSubmission> findLatestBySession(String sessionId) {
    return contactSubmissionRepository.findLatestBySessionId(sessionId);
  }

  public Optional<ContactSubmission> findByIdAndSession(long submissionId, String sessionId) {
    return contactSubmissionRepository.findByIdAndSessionId(submissionId, sessionId);
  }
}
