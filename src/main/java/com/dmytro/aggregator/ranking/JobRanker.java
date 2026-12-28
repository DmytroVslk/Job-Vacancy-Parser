package com.dmytro.aggregator.ranking;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import org.springframework.stereotype.Component;

import com.dmytro.aggregator.domain.JobPosting;
import com.dmytro.aggregator.search.JobSearchCriteria;

import static java.util.Comparator.nullsLast;
import static java.util.Comparator.reverseOrder;

@Component
public class JobRanker {

    private final JobRelevanceScorer relevanceScorer;

    public JobRanker(JobRelevanceScorer relevanceScorer) {
        this.relevanceScorer = relevanceScorer;
    }

    public List<JobPosting> sort(List<JobPosting> jobs, JobSearchCriteria criteria) {
        var sortedJobs = new ArrayList<>(jobs);
        sortedJobs.sort(getSortOrder(criteria));
        return sortedJobs;
    }

    private Comparator<JobPosting> getSortOrder(JobSearchCriteria criteria) {
        // Reuse each postings score during this sort without hashing all its fields.
        var scores = new IdentityHashMap<JobPosting, Integer>();
        Function<JobPosting, Integer> calculateScore = job -> relevanceScorer.score(job, criteria);
        Comparator<JobPosting> byRelevance = Comparator.<JobPosting>comparingInt(
                job -> scores.computeIfAbsent(job, calculateScore)).reversed();

        return switch (criteria.sortOption()) {
            case RELEVANCE -> byRelevance;
            case NEWEST -> Comparator.comparing(JobPosting::postedDate, nullsLast(reverseOrder()))
                    .thenComparing(byRelevance);
            case SALARY -> Comparator.comparing(JobRanker::salaryAmount, nullsLast(reverseOrder()))
                    .thenComparing(byRelevance);
            case COMPANY -> Comparator.comparing(JobRanker::normalizedCompanyName)
                    .thenComparing(byRelevance);
        };
    }

    private static BigDecimal salaryAmount(JobPosting job) {
        return job.salary() == null ? null : job.salary().maximumAmount();
    }

    private static String normalizedCompanyName(JobPosting job) {
        var name = job.companyName();
        return name == null ? "" : name.toLowerCase(Locale.ROOT);
    }
}
