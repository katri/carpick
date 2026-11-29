package com.example.e2e;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.PlaywrightException;

/** Launches Chromium for e2e without requiring Playwright's bundled browser download. */
final class E2eBrowserSupport {

  private E2eBrowserSupport() {}

  static Browser launch(Playwright playwright, boolean headless) {
    BrowserType.LaunchOptions options = new BrowserType.LaunchOptions().setHeadless(headless);
    boolean ci = Boolean.parseBoolean(System.getenv().getOrDefault("CI", "false"));
    if (ci) {
      return playwright.chromium().launch(options);
    }

    String channel = System.getenv("CARPICK_E2E_BROWSER_CHANNEL");
    if (channel != null && !channel.isBlank()) {
      return playwright.chromium().launch(options.setChannel(channel.trim()));
    }

    for (String candidate : new String[] {"msedge", "chrome"}) {
      try {
        return playwright
            .chromium()
            .launch(new BrowserType.LaunchOptions().setHeadless(headless).setChannel(candidate));
      } catch (PlaywrightException ignored) {
        // try next installed channel
      }
    }

    try {
      return playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(headless));
    } catch (PlaywrightException bundledFailed) {
      throw new IllegalStateException(
          "No browser for e2e. Install Edge/Chrome, set CARPICK_E2E_BROWSER_CHANNEL, or on CI/"
              + "Linux run: ./gradlew playwrightInstall",
          bundledFailed);
    }
  }
}
