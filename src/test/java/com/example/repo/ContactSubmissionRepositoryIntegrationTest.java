package com.example.repo;

import com.example.SubmissionNotFoundException;
import com.example.domain.ContactSubmission;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest
class ContactSubmissionRepositoryIntegrationTest {

    @Inject
    ContactSubmissionRepository repository;

    @Test
    void roundTripThroughDatabase() {
        String session = UUID.randomUUID().toString();
        repository.insert(session, "Kati", "+372 123", false, List.of(29L, 36L));

        ContactSubmission loaded = repository.findLatestBySessionId(session).orElseThrow();

        assertEquals("Kati", loaded.fullName());
        assertEquals("+372 123", loaded.phone());
        assertFalse(loaded.validDrivingLicense());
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
    void findLatestBySessionIdEmptyForUnknownSession() {
        assertTrue(repository.findLatestBySessionId(UUID.randomUUID().toString()).isEmpty());
    }

    @Test
    void findByIdAndSessionIdReturnsEmptyWhenMissing() {
        String session = UUID.randomUUID().toString();
        repository.insert(session, "Test", "+372", true, List.of(15L));
        long id = repository.findLatestBySessionId(session).orElseThrow().id();

        assertTrue(repository.findByIdAndSessionId(id, UUID.randomUUID().toString()).isEmpty());
        assertTrue(repository.findByIdAndSessionId(9_999_999L, session).isEmpty());
    }

    @Test
    void findByIdAndSessionIdLoadsExistingRow() {
        String session = UUID.randomUUID().toString();
        repository.insert(session, "Find Me", "+372", false, List.of(15L, 16L));
        ContactSubmission latest = repository.findLatestBySessionId(session).orElseThrow();

        ContactSubmission byId = repository
                .findByIdAndSessionId(latest.id(), session)
                .orElseThrow();

        assertEquals(latest.id(), byId.id());
        assertEquals("Find Me", byId.fullName());
        assertEquals(List.of(15L, 16L), byId.carBrandIds());
    }

    @Test
    void updateMutatesExistingSubmission() {
        String session = UUID.randomUUID().toString();
        repository.insert(session, "Before", "+1", true, List.of(15L));
        long id = repository.findLatestBySessionId(session).orElseThrow().id();

        repository.update(id, session, "After", "+2", false, List.of(16L));

        ContactSubmission updated = repository.findByIdAndSessionId(id, session).orElseThrow();
        assertEquals("After", updated.fullName());
        assertEquals("+2", updated.phone());
        assertFalse(updated.validDrivingLicense());
        assertEquals(List.of(16L), updated.carBrandIds());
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