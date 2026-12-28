package com.dmytro.aggregator.app;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app")
public record AppConfig(
        String adzunaAppId,
        String adzunaAppKey,
        @DefaultValue("us") String adzunaCountry,
        @DefaultValue("") String joobleApiKey,
        @DefaultValue("") String openWebNinjaApiKey
) {}