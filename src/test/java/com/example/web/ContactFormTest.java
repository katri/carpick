package com.example.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ContactFormTest {

  @Test
  void nullCarBrandIdsBecomesEmptyList() {
    ContactForm form = new ContactForm();

    form.setCarBrandIds(null);

    assertTrue(form.getCarBrandIds().isEmpty());
  }

  @Test
  void resolvedSubmissionIdEmptyWhenBlankOrMissing() {
    ContactForm form = new ContactForm();
    assertNull(form.resolvedSubmissionId());
    form.setSubmissionId("  ");
    assertNull(form.resolvedSubmissionId());
  }

  @Test
  void resolvedSubmissionIdParsesNumericValue() {
    ContactForm form = new ContactForm();
    form.setSubmissionId("42");
    assertEquals(42L, form.resolvedSubmissionId());
  }

  @Test
  void resolvedSubmissionIdRejectsInvalidValue() {
    ContactForm form = new ContactForm();
    form.setSubmissionId("abc");
    assertNull(form.resolvedSubmissionId());
    form.setSubmissionId("0");
    assertNull(form.resolvedSubmissionId());
    form.setSubmissionId("999999999999999999999999999999");
    assertNull(form.resolvedSubmissionId());
  }

  @Test
  void keepsProvidedCarBrandIds() {
    ContactForm form = new ContactForm();

    form.setCarBrandIds(List.of(10L, 20L));

    assertEquals(List.of(10L, 20L), form.getCarBrandIds());
  }
}
