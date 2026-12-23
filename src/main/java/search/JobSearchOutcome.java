package search;

import java.util.ArrayList;
import java.util.List;

import domain.JobPosting;

// Review #9: The search outcome carries jobs. Provider diagnostics go to the log.
public record JobSearchOutcome(List<JobPosting> jobs) {

    public JobSearchOutcome {
        jobs = jobs == null ? new ArrayList<>() : jobs;
    }
}
