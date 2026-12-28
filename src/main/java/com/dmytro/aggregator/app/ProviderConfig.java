package com.dmytro.aggregator.app;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.dmytro.aggregator.provider.AdzunaJobProvider;
import com.dmytro.aggregator.provider.JoobleJobProvider;
import com.dmytro.aggregator.provider.OpenWebNinjaJobProvider;
import com.dmytro.aggregator.provider.OpenWebNinjaJobProvider.Source;

@Configuration
public class ProviderConfig {

    @Bean
    public AdzunaJobProvider adzunaProvider(AppConfig config) {
        return new AdzunaJobProvider(config.adzunaAppId(), config.adzunaAppKey(), config.adzunaCountry());
    }

    @Bean
    @ConditionalOnExpression("'${app.jooble-api-key:}' != ''")
    public JoobleJobProvider joobleProvider(AppConfig config) {
        return new JoobleJobProvider(config.joobleApiKey());
    }

    @Bean
    @ConditionalOnExpression("'${app.openwebninja-api-key:}' != ''")
    public OpenWebNinjaJobProvider linkedInProvider(AppConfig config) {
        return new OpenWebNinjaJobProvider(config.openWebNinjaApiKey(), Source.LINKEDIN);
    }

    @Bean
    @ConditionalOnExpression("'${app.openwebninja-api-key:}' != ''")
    public OpenWebNinjaJobProvider glassdoorProvider(AppConfig config) {
        return new OpenWebNinjaJobProvider(config.openWebNinjaApiKey(), Source.GLASSDOOR);
    }

    @Bean
    @ConditionalOnExpression("'${app.openwebninja-api-key:}' != ''")
    public OpenWebNinjaJobProvider indeedProvider(AppConfig config) {
        return new OpenWebNinjaJobProvider(config.openWebNinjaApiKey(), Source.INDEED);
    }
}