package com.dmytro.aggregator.provider;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.dmytro.aggregator.domain.JobPosting;

@Component
public class ExternalJobSearch {

    private static final Logger log = LoggerFactory.getLogger(ExternalJobSearch.class);
    private static final long SEARCH_TIMEOUT_SECONDS = 20;

    private final List<JobProvider> providers;
    private final ExecutorService executor;

    public ExternalJobSearch(List<JobProvider> providers, ExecutorService executor) {
        this.providers = providers;
        this.executor = executor;
        log.info("Enabled job providers: {}", providers.stream().map(JobProvider::getSourceName).toList());
    }

    public List<ProviderJobs> fetch(String location, String position) {
        var searches = createSearches(location, position);
        return executeSearches(searches);
    }

    private List<Callable<ProviderJobs>> createSearches(String location, String position) {
        return providers.stream()
                .<Callable<ProviderJobs>>map(provider -> () -> new ProviderJobs(
                        provider.getSourceName(), provider.getJobPostings(location, position)))
                .toList();
    }

    private List<ProviderJobs> executeSearches(List<Callable<ProviderJobs>> searches) {
        var providerJobs = new ArrayList<ProviderJobs>(searches.size());
        try {
            var results = executor.invokeAll(searches, SEARCH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            for (int index = 0; index < results.size(); index++) {
                var source = providers.get(index).getSourceName();
                var result = results.get(index);
                if (result.isCancelled()) {
                    log.warn("Search timed out for provider {} after {} s", source, SEARCH_TIMEOUT_SECONDS);
                    continue;
                }
                try {
                    providerJobs.add(result.get());
                } catch (ExecutionException e) {
                    var cause = e.getCause();
                    if (cause instanceof Error error) {
                        throw error;
                    }
                    log.warn("Search failed for provider {}", source, cause);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProviderException("Job search was interrupted.", e);
        }
        return providerJobs;
    }
    public record ProviderJobs(String source, List<JobPosting> jobs) {}
}
