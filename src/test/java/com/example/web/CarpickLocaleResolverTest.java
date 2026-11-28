package com.example.web;

import io.micronaut.http.HttpMethod;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.cookie.Cookie;
import io.micronaut.http.simple.SimpleHttpRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CarpickLocaleResolverTest {

    @Test
    void resolvesFromLanguageCookieOrDefaultsToEstonian() {
        LocaleCookies localeCookies = new LocaleCookies(false);
        CarpickLocaleResolver resolver = new CarpickLocaleResolver(localeCookies);

        SimpleHttpRequest<Void> withEn = new SimpleHttpRequest<>(HttpMethod.GET, "/", null);
        withEn.cookie(Cookie.of(LocaleCookies.NAME, "en"));
        assertEquals("en", resolver.resolve(withEn).orElseThrow().getLanguage());

        SimpleHttpRequest<Void> withEt = new SimpleHttpRequest<>(HttpMethod.GET, "/", null);
        withEt.cookie(Cookie.of(LocaleCookies.NAME, "et"));
        assertEquals("et", resolver.resolve(withEt).orElseThrow().getLanguage());

        HttpRequest<?> missing = new SimpleHttpRequest<>(HttpMethod.GET, "/", null);
        assertEquals("et", resolver.resolveOrDefault(missing).getLanguage());
    }
}