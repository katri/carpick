package com.example.service;

import com.example.domain.ContactSubmission;
import com.example.web.ContactForm;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@MicronautTest
class ContactServiceTest {

    @Inject
    ContactService contactService;

    @Test
    void saveUpdatesSameSessionInsteadOfInsertingAgain() {
        String session = UUID.randomUUID().toString();
        ContactForm first = form("Ülle Uns", "+372 1", List.of(29L));
        contactService.save(session, first);

        ContactForm second = form("Ülle Uus", "+372 2", List.of(36L));
        contactService.save(session, second);

        ContactSubmission saved = contactService.findBySession(session).orElseThrow();
        assertEquals("Ülle Uus", saved.fullName());
        assertEquals("+372 2", saved.phone());
        assertEquals(List.of(36L), saved.carBrandIds());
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