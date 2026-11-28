package com.example.web;

import io.micronaut.context.annotation.Primary;
import io.micronaut.context.annotation.Replaces;
import io.micronaut.core.annotation.NonNull;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.server.util.locale.CompositeHttpLocaleResolver;
import io.micronaut.http.server.util.locale.HttpLocaleResolver;
import jakarta.inject.Singleton;

import java.util.Locale;
import java.util.Optional;

@Singleton
@Primary
@Replaces(CompositeHttpLocaleResolver.class)
final class CarpickLocaleResolver implements HttpLocaleResolver {

    private final LocaleCookies localeCookies;

    CarpickLocaleResolver(LocaleCookies localeCookies) {
        this.localeCookies = localeCookies;
    }

    @Override
    public Optional<Locale> resolve(HttpRequest<?> request) {
        return request.getCookies()
                .findCookie(LocaleCookies.NAME)
                .flatMap(cookie -> localeCookies.normalize(Optional.ofNullable(cookie.getValue())))
                .map(localeCookies::toLocale);
    }

    @Override
    @NonNull
    public Locale resolveOrDefault(@NonNull HttpRequest<?> request) {
        return resolve(request).orElseGet(localeCookies::defaultLocale);
    }

}