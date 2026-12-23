package search;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import deduplication.ExactJobDuplicateDetector;
import deduplication.JobDuplicateDetector;
import domain.JobPosting;
import provider.ExternalJobSearch;
import provider.JobProvider;
import ranking.JobRelevanceScorer;
import ranking.WeightedJobRelevanceScorer;

public class DefaultJobSearchService implements JobSearchService {

    private final ExternalJobSearch externalJobSearch;
    private final JobProcessor jobProcessor = new JobProcessor();
    private final JobRelevanceScorer relevanceScorer = new WeightedJobRelevanceScorer();
    private final JobDuplicateDetector duplicateDetector = new ExactJobDuplicateDetector();

    public DefaultJobSearchService(List<JobProvider> providers) {
        this.externalJobSearch = new ExternalJobSearch(providers);
    }

    @Override
    public JobSearchOutcome search(JobSearchCriteria criteria) {
        var fetched = externalJobSearch.fetch(criteria.location(), criteria.position());
        var jobs = jobProcessor.process(fetched, criteria);
        sortJobs(jobs, criteria);
        return new JobSearchOutcome(duplicateDetector.removeDuplicates(jobs));
    }

    private void sortJobs(List<JobPosting> jobs, JobSearchCriteria criteria) {
        jobs.sort((first, second) -> compareJobs(first, second, criteria));
    }

    private int compareJobs(JobPosting first, JobPosting second, JobSearchCriteria criteria) {
        int result = switch (criteria.sortOption()) {
            case NEWEST -> compareDescending(first.postedDate(), second.postedDate());
            case SALARY -> compareDescending(salaryAmount(first), salaryAmount(second));
            case COMPANY -> compareAscending(
                first.companyName(),
                second.companyName()
            );
            case RELEVANCE -> compareRelevance(first, second, criteria);
        };

        if (result != 0) {
            return result;
        }
        return compareRelevance(first, second, criteria);
    }

    private int compareRelevance(JobPosting first, JobPosting second, JobSearchCriteria criteria) {
        return Integer.compare(
                relevanceScorer.score(second, criteria),
                relevanceScorer.score(first, criteria)
        );
    }

    private int compareAscending(String firstValue, String secondValue) {
        return normalize(firstValue).compareTo(normalize(secondValue));
    }

    private <T extends Comparable<T>> int compareDescending(T firstValue, T secondValue) {
        if (firstValue == null && secondValue == null) {
            return 0;
        }
        if (firstValue == null) {
            return 1;
        }
        if (secondValue == null) {
            return -1;
        }
        return secondValue.compareTo(firstValue);
    }

    private BigDecimal salaryAmount(JobPosting job) {
        return job.salary() == null ? null : job.salary().maximumAmount();
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}
