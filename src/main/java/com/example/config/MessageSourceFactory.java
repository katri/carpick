package com.example.config;

import io.micronaut.context.MessageSource;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Primary;
import io.micronaut.context.i18n.ResourceBundleMessageSource;
import jakarta.inject.Singleton;

import java.util.Locale;

@Factory
class MessageSourceFactory {

    @Singleton
    @Primary
    MessageSource messageSource() {
        return new ResourceBundleMessageSource("messages", Locale.forLanguageTag("et"));
    }
}