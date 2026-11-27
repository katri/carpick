package com.example.service;

import com.example.domain.ContactSubmission;
import com.example.web.ContactForm;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@MicronautTest
class ContactServiceTest {

    @Inject
    ContactService contactService;

    @Test
    void createInsertsNewRowEachTimeForSameSession() {
        String session = UUID.randomUUID().toString();
        contactService.create(session, form("Ülle Uns", "+372 1", List.of(29L)));
        contactService.create(session, form("Ülle Uus", "+372 2", List.of(36L)));

        ContactSubmission latest = contactService.findLatestBySession(session).orElseThrow();
        assertEquals("Ülle Uus", latest.fullName());

        ContactForm editForm = form("Ülle Parandatud", "+372 3", List.of(15L));
        contactService.update(latest.id(), session, editForm);

        ContactSubmission afterUpdate = contactService.findLatestBySession(session).orElseThrow();
        assertEquals(latest.id(), afterUpdate.id());
        assertEquals("Ülle Parandatud", afterUpdate.fullName());
        assertEquals("+372 3", afterUpdate.phone());
        assertEquals(List.of(15L), afterUpdate.carBrandIds());
    }

    @Test
    void updateDoesNotChangeSubmissionId() {
        String session = UUID.randomUUID().toString();
        contactService.create(session, form("A", "+1", List.of(29L)));
        ContactSubmission first = contactService.findLatestBySession(session).orElseThrow();
        contactService.create(session, form("B", "+2", List.of(36L)));
        ContactSubmission latest = contactService.findLatestBySession(session).orElseThrow();
        assertNotEquals(first.id(), latest.id());

        contactService.update(latest.id(), session, form("B muudetud", "+2", List.of(36L)));
        ContactSubmission updated = contactService.findLatestBySession(session).orElseThrow();
        assertEquals(latest.id(), updated.id());
        assertEquals("B muudetud", updated.fullName());
    }

    private static ContactForm form(String fullName, String phone, List<Long> brandIds) {
        ContactForm form = new ContactForm();
        form.setFullName(fullName);
        form.setPhone(phone);
        form.setCarBrandIds(brandIds);
        form.setValidDrivingLicense("true");
        return form;
    }
}