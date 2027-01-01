package com.dmytro.aggregator.app;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ExecutorConfig {

    private static final int MAX_CONCURRENT_PROVIDER_SEARCHES = 5; //to be configurable if needed

    @Bean(destroyMethod = "shutdownNow")
    public ExecutorService providerSearchExecutor() {
        return Executors.newFixedThreadPool(
                MAX_CONCURRENT_PROVIDER_SEARCHES,
                Thread.ofPlatform().daemon().name("job-provider-", 0).factory());
    }
}
