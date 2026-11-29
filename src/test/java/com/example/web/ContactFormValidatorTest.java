package com.example.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.domain.ContactSubmission;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

@MicronautTest
class ContactFormValidatorTest {

  private static final Locale ET = Locale.forLanguageTag("et");

  @Inject ContactFormValidator validator;

  @Test
  void validFormHasNoErrors() {
    ContactForm form = validForm();
    assertTrue(validator.validate(form, Set.of(15L, 36L), ET).isEmpty());
    assertEquals("+3725123456", form.getPhone());
  }

  @Test
  void phoneWithSeparatorsIsNormalizedOnSave() {
    ContactForm form = validForm();
    form.setPhone("+372 5123-4567");

    assertTrue(validator.validate(form, Set.of(15L), ET).isEmpty());
    assertEquals("+37251234567", form.getPhone());
  }

  @Test
  void invalidPhoneProducesError() {
    ContactForm form = validForm();
    form.setPhone("not-a-phone");

    Map<String, String> errors = validator.validate(form, Set.of(15L), ET);
    assertTrue(errors.containsKey("phone"));
  }

  @Test
  void acceptsFiveDigitPhone() {
    ContactForm form = validForm();
    form.setPhone("51234");

    assertTrue(validator.validate(form, Set.of(15L), ET).isEmpty());
    assertEquals("51234", form.getPhone());
  }

  @Test
  void rejectsFourDigitPhone() {
    ContactForm form = validForm();
    form.setPhone("5123");

    Map<String, String> errors = validator.validate(form, Set.of(15L), ET);
    assertTrue(errors.containsKey("phone"));
  }

  @Test
  void rejectsPhoneWithMoreThanFifteenDigits() {
    ContactForm form = validForm();
    form.setPhone("1234567890123456");

    Map<String, String> errors = validator.validate(form, Set.of(15L), ET);
    assertTrue(errors.containsKey("phone"));
  }

  @Test
  void rejectsPhoneWithEmbeddedPlusSign() {
    ContactForm form = validForm();
    form.setPhone("51234+99");

    Map<String, String> errors = validator.validate(form, Set.of(15L), ET);
    assertTrue(errors.containsKey("phone"));
  }

  @Test
  void missingFieldsProduceErrors() {
    ContactForm form = new ContactForm();
    Map<String, String> errors = validator.validate(form, Set.of(1L), ET);
    assertFalse(errors.isEmpty());
    assertEquals(4, errors.size());
  }

  @Test
  void eiAnswerIsValidWithoutLicenceError() {
    ContactForm form = validForm();
    form.setValidDrivingLicense("false");
    assertTrue(validator.validate(form, Set.of(15L), ET).isEmpty());
  }

  @Test
  void nonBooleanDrivingLicenseAnswerFails() {
    ContactForm form = validForm();
    form.setValidDrivingLicense("maybe");
    Map<String, String> errors = validator.validate(form, Set.of(15L), ET);
    assertTrue(errors.containsKey("validDrivingLicense"));
  }

  @Test
  void invalidCarBrandIdFails() {
    ContactForm form = validForm();
    form.setCarBrandIds(List.of(999L));
    Map<String, String> errors = validator.validate(form, Set.of(15L), ET);
    assertTrue(errors.containsKey("carBrandIds"));
  }

  @Test
  void duplicateCarBrandIdFails() {
    ContactForm form = validForm();
    form.setCarBrandIds(List.of(15L, 15L));
    Map<String, String> errors = validator.validate(form, Set.of(15L), ET);
    assertTrue(errors.containsKey("carBrandIds"));
  }

  @Test
  void fullNameOver255CharactersFails() {
    ContactForm form = validForm();
    form.setFullName("x".repeat(ContactFormValidator.MAX_FULL_NAME_LENGTH + 1));
    Map<String, String> errors = validator.validate(form, Set.of(15L), ET);
    assertTrue(errors.containsKey("fullName"));
  }

  @Test
  void invalidSubmissionIdFails() {
    ContactForm form = validForm();
    form.setSubmissionId("not-a-number");
    Map<String, String> errors = validator.validate(form, Set.of(15L), ET);
    assertTrue(errors.containsKey("submissionId"));
  }

  @Test
  void blankSubmissionIdIsAllowed() {
    ContactForm form = validForm();
    form.setSubmissionId("   ");
    assertTrue(validator.validate(form, Set.of(15L), ET).isEmpty());
  }

  @Test
  void zeroSubmissionIdFails() {
    ContactForm form = validForm();
    form.setSubmissionId("0");
    Map<String, String> errors = validator.validate(form, Set.of(15L), ET);
    assertTrue(errors.containsKey("submissionId"));
  }

  @Test
  void oversizedSubmissionIdFails() {
    ContactForm form = validForm();
    form.setSubmissionId("999999999999999999999999999999");
    Map<String, String> errors = validator.validate(form, Set.of(15L), ET);
    assertTrue(errors.containsKey("submissionId"));
  }

  @Test
  void maxLongSubmissionIdIsAllowed() {
    ContactForm form = validForm();
    form.setSubmissionId(String.valueOf(Long.MAX_VALUE));
    assertTrue(validator.validate(form, Set.of(15L), ET).isEmpty());
  }

  @Test
  void applyToFormCopiesSavedValues() {
    ContactForm form = new ContactForm();
    ContactSubmission saved =
        new ContactSubmission(
            1,
            "s",
            "Mari Maasikas",
            "+372555",
            true,
            Instant.now(),
            Instant.now(),
            List.of(15L, 17L));
    validator.applyToForm(form, saved);
    assertEquals("Mari Maasikas", form.getFullName());
    assertEquals("+372555", form.getPhone());
    assertEquals(List.of(15L, 17L), form.getCarBrandIds());
    assertEquals("true", form.getValidDrivingLicense());
    assertEquals("1", form.getSubmissionId());
  }

  @Test
  void applyToFormCopiesEiAnswerAsFalse() {
    ContactForm form = new ContactForm();
    ContactSubmission saved =
        new ContactSubmission(
            1, "s", "Kati", "555", false, Instant.now(), Instant.now(), List.of(1L));
    validator.applyToForm(form, saved);
    assertEquals("false", form.getValidDrivingLicense());
  }

  private static ContactForm validForm() {
    ContactForm form = new ContactForm();
    form.setFullName("Test User");
    form.setPhone("+372 5123456");
    form.setCarBrandIds(List.of(15L));
    form.setValidDrivingLicense("true");
    return form;
  }
}
