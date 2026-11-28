package com.example.web;

import io.micronaut.context.MessageSource;
import jakarta.inject.Singleton;

import java.util.Locale;

@Singleton
public final class UiMessages {

    private final MessageSource messageSource;

    UiMessages(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public String get(String code, Locale locale) {
        return messageSource.getRequiredMessage(
                code,
                MessageSource.MessageContext.of(locale)
        );
    }
}