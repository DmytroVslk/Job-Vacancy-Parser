package com.dmytro.aggregator.ranking;

import com.dmytro.aggregator.domain.JobPosting;
import com.dmytro.aggregator.search.JobSearchCriteria;

public interface JobRelevanceScorer {
    int score(JobPosting job, JobSearchCriteria criteria);
}
