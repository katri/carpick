package com.example.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
import io.micronaut.runtime.server.EmbeddedServer;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Browser-level happy path: submit, flash success, edit-latest update, reload persistence. */
@MicronautTest
class ContactFormHappyPathE2eTest {

  private static Playwright playwright;
  private static Browser browser;

  @Inject EmbeddedServer server;

  @BeforeAll
  static void launchBrowser() {
    playwright = Playwright.create();
    boolean headless = Boolean.parseBoolean(System.getenv().getOrDefault("CI", "false"));
    browser = E2eBrowserSupport.launch(playwright, headless);
  }

  @AfterAll
  static void closeBrowser() {
    if (browser != null) {
      browser.close();
    }
    if (playwright != null) {
      playwright.close();
    }
  }

  @Test
  void fullContactFormJourney() {
    assertTrue(server.isRunning(), "embedded server must be running for e2e");

    String baseUrl = server.getURI().toString().replaceAll("/$", "");

    try (var context = browser.newContext()) {
      Page page = context.newPage();
      page.navigate(baseUrl + "/");

      Locator brandSelect = page.locator("#carBrandIds");
      assertThat(brandSelect).isVisible();
      assertThat(brandSelect.locator("option[value='15']")).containsText("BMW");
      assertThat(brandSelect.locator("option[value='16']")).containsText("3 seeria");

      brandSelect.selectOption(new String[] {"15", "16"});
      page.locator("#fullName").fill("Mari E2E");
      page.locator("#phone").fill("5551234");
      page.locator("#license-yes").check();

      page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Salvesta")).click();

      Locator success = page.locator(".alert-success");
      assertThat(success).containsText("Andmed on salvestatud.");
      assertThat(page.locator("#fullName")).hasValue("");

      page.locator("#edit-latest-btn").click();
      assertThat(page.locator(".alert-info")).containsText("Muudate viimati sisestatud andmeid");
      assertThat(page.locator("#fullName")).hasValue("Mari E2E");
      assertThat(page.locator("#phone")).hasValue("5551234");

      page.locator("#fullName").fill("Mari Updated");
      page.locator("#phone").fill("5559876");
      page.locator("#license-no").check();
      page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Salvesta")).click();

      assertThat(page.locator(".alert-success")).containsText("Andmed on salvestatud.");

      page.reload();
      page.locator("#edit-latest-btn").click();

      assertThat(page.locator("#fullName")).hasValue("Mari Updated");
      assertThat(page.locator("#phone")).hasValue("5559876");
      assertThat(page.locator("#license-no")).isChecked();
      Locator brandsAfterReload = page.locator("#carBrandIds");
      Object selected =
          brandsAfterReload.evaluate(
              "el => Array.from(el.selectedOptions).map(o => o.value).sort().join(',')");
      assertTrue(
          "15,16".equals(selected), () -> "expected brands 15 and 16 selected, got: " + selected);
    }
  }
}
