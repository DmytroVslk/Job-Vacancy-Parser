package search;

import java.util.List;

import deduplication.ExactJobDuplicateDetector;
import deduplication.JobDuplicateDetector;
import domain.JobPosting;
import provider.ExternalJobSearch;
import provider.JobProvider;
import ranking.JobRanker;
import ranking.WeightedJobRelevanceScorer;

public class DefaultJobSearchService {

    private final ExternalJobSearch externalJobSearch;
    private final JobProcessor jobProcessor = new JobProcessor();
    private final JobRanker jobRanker = new JobRanker(new WeightedJobRelevanceScorer());
    private final JobDuplicateDetector duplicateDetector = new ExactJobDuplicateDetector();

    public DefaultJobSearchService(List<JobProvider> providers) {
        this.externalJobSearch = new ExternalJobSearch(providers);
    }

    public List<JobPosting> search(JobSearchCriteria criteria) {
        var foundJobs = externalJobSearch.fetch(criteria.location(), criteria.position());
        var jobs = jobProcessor.process(foundJobs, criteria);
        var sortedJobs = jobRanker.sort(jobs, criteria);
        return duplicateDetector.removeDuplicates(sortedJobs);
    }
}
