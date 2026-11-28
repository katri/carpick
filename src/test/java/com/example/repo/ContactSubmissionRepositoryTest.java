package com.example.repo;

import com.example.SubmissionNotFoundException;
import com.example.domain.ContactSubmission;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ContactSubmissionRepositoryTest {

    @Test
    void findLatestBySessionIdWrapsSqlExceptionWhenConnectionFails() {
        SQLException cause = new SQLException("load failed");
        var repo = new ContactSubmissionRepository(JdbcTestSupport.dataSourceRejectingConnections(cause));

        RepositoryException error = assertThrows(
                RepositoryException.class,
                () -> repo.findLatestBySessionId("session-1")
        );

        assertEquals("Failed to load contact submission", error.getMessage());
        assertSame(cause, error.getCause());
    }

    @Test
    void insertWrapsSqlExceptionWhenConnectionFails() {
        SQLException cause = new SQLException("connect failed");
        var repo = new ContactSubmissionRepository(JdbcTestSupport.dataSourceRejectingConnections(cause));

        RepositoryException error = assertThrows(
                RepositoryException.class,
                () -> repo.insert("s", "Name", "+372", true, List.of(1L))
        );

        assertEquals("Failed to save contact submission", error.getMessage());
        assertSame(cause, error.getCause());
    }

    @MicronautTest
    static class Integration {

        @Inject
        ContactSubmissionRepository repository;

        @Test
        void roundTripThroughDatabase() {
            String session = UUID.randomUUID().toString();
            repository.insert(session, "Kati", "+372 123", false, List.of(29L, 36L));

            ContactSubmission loaded = repository.findLatestBySessionId(session).orElseThrow();

            assertEquals("Kati", loaded.fullName());
            assertEquals("+372 123", loaded.phone());
            assertEquals(false, loaded.validDrivingLicense());
            assertEquals(List.of(29L, 36L), loaded.carBrandIds());
        }

        @Test
        void insertCreatesMultipleRowsPerSession() {
            String session = UUID.randomUUID().toString();
            repository.insert(session, "First", "+1", true, List.of(15L));
            repository.insert(session, "Second", "+2", true, List.of(16L));

            ContactSubmission latest = repository.findLatestBySessionId(session).orElseThrow();
            assertEquals("Second", latest.fullName());
        }

        @Test
        void updateRequiresMatchingSessionId() {
            String ownerSession = UUID.randomUUID().toString();
            String otherSession = UUID.randomUUID().toString();
            repository.insert(ownerSession, "Owner", "+1", true, List.of(15L));
            long id = repository.findLatestBySessionId(ownerSession).orElseThrow().id();

            assertThrows(
                    SubmissionNotFoundException.class,
                    () -> repository.update(id, otherSession, "Hacker", "+2", false, List.of(16L))
            );

            ContactSubmission unchanged = repository.findByIdAndSessionId(id, ownerSession).orElseThrow();
            assertEquals("Owner", unchanged.fullName());
        }
    }
}