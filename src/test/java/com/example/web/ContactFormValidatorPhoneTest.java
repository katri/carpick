package com.example.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ContactFormValidatorPhoneTest {

  @Test
  void normalizeStripsCommonSeparators() {
    assertEquals("+3725123456", ContactFormValidator.normalizePhone("+372 512 3456"));
    assertEquals("5551234", ContactFormValidator.normalizePhone("(555) 123-4"));
  }

  @Test
  void normalizeRejectsInvalidCharacters() {
    assertNull(ContactFormValidator.normalizePhone("555#1234"));
  }
}
