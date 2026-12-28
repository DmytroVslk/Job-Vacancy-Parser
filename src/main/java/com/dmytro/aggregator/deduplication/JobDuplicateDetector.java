package com.dmytro.aggregator.deduplication;

import java.util.List;

import com.dmytro.aggregator.domain.JobPosting;

public interface JobDuplicateDetector {
    List<JobPosting> removeDuplicates(List<JobPosting> jobs);
}
