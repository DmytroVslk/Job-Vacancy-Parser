package com.dmytro.aggregator.search;

import java.util.List;

import org.springframework.stereotype.Service;

import com.dmytro.aggregator.deduplication.JobDuplicateDetector;
import com.dmytro.aggregator.domain.JobPosting;
import com.dmytro.aggregator.provider.ExternalJobSearch;
import com.dmytro.aggregator.ranking.JobRanker;

@Service
public class DefaultJobSearchService {

    private final ExternalJobSearch externalJobSearch;
    private final JobProcessor jobProcessor;
    private final JobRanker jobRanker;
    private final JobDuplicateDetector duplicateDetector;

    public DefaultJobSearchService(
            ExternalJobSearch externalJobSearch,
            JobProcessor jobProcessor,
            JobRanker jobRanker,
            JobDuplicateDetector duplicateDetector
    ) {
        this.externalJobSearch = externalJobSearch;
        this.jobProcessor = jobProcessor;
        this.jobRanker = jobRanker;
        this.duplicateDetector = duplicateDetector;
    }

    public List<JobPosting> search(JobSearchCriteria criteria) {
        var foundJobs = externalJobSearch.fetch(criteria.location(), criteria.position());
        var jobs = jobProcessor.process(foundJobs, criteria);
        var sortedJobs = jobRanker.sort(jobs, criteria);
        return duplicateDetector.removeDuplicates(sortedJobs);
    }
}