package com.dmytro.aggregator.deduplication;

import java.util.List;

import org.springframework.stereotype.Component;

import com.dmytro.aggregator.domain.JobPosting;

@Component
public class ExactJobDuplicateDetector implements JobDuplicateDetector {

    @Override
    public List<JobPosting> removeDuplicates(List<JobPosting> jobs) {
        return jobs.stream()
                .filter(new DistinctJobPredicate())
                .toList();
    }

}
