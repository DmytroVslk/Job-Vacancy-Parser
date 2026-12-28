package com.dmytro.aggregator.provider;

import java.util.List;

import com.dmytro.aggregator.domain.JobPosting;

/**
 * Adapter contract for any external job data source.
 *
 * Provider implementations translate a generic location and optional role
 * query into their API-specific request and return normalized job postings.
 */
public interface JobProvider {
    /**
     * Returns the source label shown for jobs returned by this provider.
     */
    String getSourceName();

    /**
     * Retrieves job postings for the selected location and role query.
     *
     * @param location required search location
     * @param position optional role keywords; blank means a broad search in the current IT/tech scope
     * @return postings mapped to the common {@link JobPosting} model, or an empty list when there are no matches
     */
    List<JobPosting> getJobPostings(String location, String position);
}
