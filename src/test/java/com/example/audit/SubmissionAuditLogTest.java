package com.example.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class SubmissionAuditLogTest {

  private ListAppender<ILoggingEvent> appender;
  private SubmissionAuditLog auditLog;

  @BeforeEach
  void setUp() {
    Logger logger = (Logger) LoggerFactory.getLogger(SubmissionAuditLog.LOGGER_NAME);
    appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    auditLog = new SubmissionAuditLog();
  }

  @AfterEach
  void tearDown() {
    Logger logger = (Logger) LoggerFactory.getLogger(SubmissionAuditLog.LOGGER_NAME);
    logger.detachAppender(appender);
  }

  @Test
  void logsCreatedEventWithSubmissionId() {
    auditLog.submissionCreated(99L);
    assertSingleInfoMessage("audit event=SUBMISSION_CREATED");
    assertTrue(lastMessage().contains("submissionId=99"));
  }

  @Test
  void logsUpdatedEventWithSubmissionId() {
    auditLog.submissionUpdated(7L);
    assertSingleInfoMessage("audit event=SUBMISSION_UPDATED");
    assertTrue(lastMessage().contains("submissionId=7"));
  }

  @Test
  void logsValidationFailedWithFieldNamesOnly() {
    auditLog.submissionValidationFailed(Optional.empty(), List.of("phone", "fullName"));
    assertSingleInfoMessage("audit event=SUBMISSION_VALIDATION_FAILED");
    String message = lastMessage();
    assertTrue(message.contains("errorFields=phone,fullName"));
    assertFalse(message.contains("submissionId="));
  }

  @Test
  void logsValidationFailedWithSubmissionIdInEditMode() {
    auditLog.submissionValidationFailed(Optional.of(12L), List.of("submissionId"));
    String message = lastMessage();
    assertTrue(message.contains("submissionId=12"));
    assertTrue(message.contains("errorFields=submissionId"));
  }

  private void assertSingleInfoMessage(String prefix) {
    assertEquals(1, appender.list.size());
    assertEquals("INFO", appender.list.get(0).getLevel().toString());
    assertTrue(lastMessage().startsWith(prefix));
    assertTrue(lastMessage().contains("timestamp="));
  }

  private String lastMessage() {
    return appender.list.get(appender.list.size() - 1).getFormattedMessage();
  }
}
