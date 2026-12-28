package com.dmytro.aggregator.search;

import java.util.List;

import com.dmytro.aggregator.deduplication.ExactJobDuplicateDetector;
import com.dmytro.aggregator.deduplication.JobDuplicateDetector;
import com.dmytro.aggregator.domain.JobPosting;
import com.dmytro.aggregator.provider.ExternalJobSearch;
import com.dmytro.aggregator.provider.JobProvider;
import com.dmytro.aggregator.ranking.JobRanker;
import com.dmytro.aggregator.ranking.WeightedJobRelevanceScorer;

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
