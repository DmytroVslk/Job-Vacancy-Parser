package com.dmytro.aggregator.provider;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.stereotype.Component;

import com.dmytro.aggregator.domain.JobPosting;

@Component
public class ExternalJobSearch {

    private static final Logger LOGGER = Logger.getLogger(ExternalJobSearch.class.getName());
    private static final int MAX_CONCURRENT_PROVIDER_SEARCHES = 5; //to be configurable if needed
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(
            MAX_CONCURRENT_PROVIDER_SEARCHES, Thread.ofPlatform().daemon().name("job-provider-", 0).factory());

    private final List<JobProvider> providers;

    public ExternalJobSearch(List<JobProvider> providers) {
        this.providers = providers;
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
            var results = EXECUTOR.invokeAll(searches);
            for (int index = 0; index < results.size(); index++) {
                try {
                    providerJobs.add(results.get(index).get());
                } catch (ExecutionException e) {
                    var cause = e.getCause();
                    if (cause instanceof Error error) {
                        throw error;
                    }
                    var source = providers.get(index).getSourceName();
                    LOGGER.log(Level.WARNING, "Search failed for provider " + source, cause);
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
