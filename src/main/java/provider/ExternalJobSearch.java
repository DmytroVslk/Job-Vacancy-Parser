package provider;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import domain.JobPosting;

public class ExternalJobSearch {

    private final JobProvider[] providers;

    public ExternalJobSearch(JobProvider... providers) {
        if (providers == null || providers.length == 0) {
            throw new IllegalArgumentException("At least one job provider is required.");
        }
        this.providers = providers.clone();
    }

    public Result fetch(String location, String position) {
        List<Callable<ProviderJobs>> searches = new ArrayList<>(providers.length);
        for (JobProvider provider : providers) {
            searches.add(() -> {
                List<JobPosting> jobs = Objects.requireNonNull(
                        provider.getJobPostings(location, position), "Provider returned a null job list.");
                return new ProviderJobs(provider.getSourceName(), jobs);
            });
        }

        List<ProviderJobs> providerJobs = new ArrayList<>(providers.length);
        List<String> warnings = new ArrayList<>();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            // Keep registration order for equal-ranked jobs and warnings.
            List<Future<ProviderJobs>> results = executor.invokeAll(searches);
            for (int index = 0; index < results.size(); index++) {
                try {
                    providerJobs.add(results.get(index).get());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof Error error) {
                        throw error;
                    }
                    String source = providers[index].getSourceName();
                    warnings.add(source + " is temporarily unavailable. Showing results from other sources.");
                    System.out.println("Job provider failed: " + source + " - " + cause.getMessage());
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProviderException("Job search was interrupted.", e);
        }

        if (providerJobs.isEmpty()) {
            throw new ProviderException("All job providers failed.");
        }
        return new Result(providerJobs, warnings);
    }

    public record Result(List<ProviderJobs> providerJobs, List<String> warnings) {}

    public record ProviderJobs(String source, List<JobPosting> jobs) {}
}
