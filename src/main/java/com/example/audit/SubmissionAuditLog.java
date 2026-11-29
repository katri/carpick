package com.example.audit;

import jakarta.inject.Singleton;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lightweight business audit trail via structured SLF4J messages. Intentionally excludes PII
 * (names, phone numbers, session identifiers, cookie values).
 */
@Singleton
public class SubmissionAuditLog {

  static final String LOGGER_NAME = "carpick.audit";

  private static final Logger AUDIT = LoggerFactory.getLogger(LOGGER_NAME);

  public void submissionCreated(long submissionId) {
    AUDIT.info(
        "audit event=SUBMISSION_CREATED timestamp={} submissionId={}", Instant.now(), submissionId);
  }

  public void submissionUpdated(long submissionId) {
    AUDIT.info(
        "audit event=SUBMISSION_UPDATED timestamp={} submissionId={}", Instant.now(), submissionId);
  }

  public void submissionValidationFailed(
      Optional<Long> submissionId, Collection<String> errorFieldNames) {
    String fields = String.join(",", errorFieldNames);
    if (submissionId.isPresent()) {
      AUDIT.info(
          "audit event=SUBMISSION_VALIDATION_FAILED timestamp={} submissionId={} errorFields={}",
          Instant.now(),
          submissionId.get(),
          fields);
    } else {
      AUDIT.info(
          "audit event=SUBMISSION_VALIDATION_FAILED timestamp={} errorFields={}",
          Instant.now(),
          fields);
    }
  }
}
