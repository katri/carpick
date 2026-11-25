package com.example.web;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContactFormTest {

    @Test
    void nullCarBrandIdsBecomesEmptyList() {
        ContactForm form = new ContactForm();

        form.setCarBrandIds(null);

        assertTrue(form.getCarBrandIds().isEmpty());
    }

    @Test
    void keepsProvidedCarBrandIds() {
        ContactForm form = new ContactForm();

        form.setCarBrandIds(List.of(10L, 20L));

        assertEquals(List.of(10L, 20L), form.getCarBrandIds());
    }
}