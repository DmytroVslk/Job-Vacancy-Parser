package search;

import java.util.List;

import deduplication.ExactJobDuplicateDetector;
import deduplication.JobDuplicateDetector;
import provider.ExternalJobSearch;
import provider.JobProvider;
import ranking.JobRanker;
import ranking.WeightedJobRelevanceScorer;

public class DefaultJobSearchService implements JobSearchService {

    private final ExternalJobSearch externalJobSearch;
    private final JobProcessor jobProcessor = new JobProcessor();
    private final JobRanker jobRanker = new JobRanker(new WeightedJobRelevanceScorer());
    private final JobDuplicateDetector duplicateDetector = new ExactJobDuplicateDetector();

    public DefaultJobSearchService(List<JobProvider> providers) {
        this.externalJobSearch = new ExternalJobSearch(providers);
    }

    @Override
    public JobSearchOutcome search(JobSearchCriteria criteria) {
        var fetched = externalJobSearch.fetch(criteria.location(), criteria.position());
        var jobs = jobProcessor.process(fetched, criteria);
        jobRanker.sort(jobs, criteria);
        return new JobSearchOutcome(duplicateDetector.removeDuplicates(jobs));
    }
}
