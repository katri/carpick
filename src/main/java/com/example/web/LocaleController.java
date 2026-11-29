package com.example.web;

import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.QueryValue;

import java.net.URI;
import java.util.Optional;
import java.util.Set;

@Controller
public class LocaleController {

    private static final Set<String> SUPPORTED = Set.of("et", "en");

    private final LocaleCookies localeCookies;

    public LocaleController(LocaleCookies localeCookies) {
        this.localeCookies = localeCookies;
    }

    @Get("/locale")
    public HttpResponse<?> setLocale(
            @QueryValue String lang,
            @QueryValue Optional<String> redirect
    ) {
        String normalized = lang == null ? "" : lang.trim().toLowerCase();
        if (!SUPPORTED.contains(normalized)) {
            return HttpResponse.seeOther(URI.create("/"))
                    .cookie(localeCookies.languageCookie(LocaleCookies.DEFAULT_LANG));
        }
        URI target = redirect
                .flatMap(LocaleController::safeLocalRedirect)
                .orElse(URI.create("/"));
        return HttpResponse.seeOther(target).cookie(localeCookies.languageCookie(normalized));
    }

    static Optional<URI> safeLocalRedirect(String redirect) {
        if (redirect == null || redirect.isBlank()) {
            return Optional.empty();
        }
        String path = redirect.trim();
        if (!path.startsWith("/") || path.startsWith("//")) {
            return Optional.empty();
        }
        URI uri = URI.create(path);
        if (uri.getScheme() != null) {
            return Optional.empty();
        }
        if (uri.getHost() != null) {
            return Optional.empty();
        }
        if (uri.getAuthority() != null && !uri.getAuthority().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(uri);
    }
}