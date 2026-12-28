package com.dmytro.aggregator.api;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.dmytro.aggregator.api.response.ErrorResponse;
import com.dmytro.aggregator.api.response.JobSearchResponse;
import com.dmytro.aggregator.api.response.JobSearchResult;
import com.dmytro.aggregator.search.DefaultJobSearchService;
import com.dmytro.aggregator.search.JobSearchCriteria;
import com.dmytro.aggregator.search.JobSortOption;

@RestController
@CrossOrigin
public class JobSearchController {

    private static final Logger log = LoggerFactory.getLogger(JobSearchController.class);

    private final DefaultJobSearchService jobSearchService;

    public JobSearchController(DefaultJobSearchService jobSearchService) {
        this.jobSearchService = jobSearchService;
    }

    @GetMapping("/search")
    public ResponseEntity<?> search(
            @RequestParam(required = false) String location,
            @RequestParam(defaultValue = "") String position,
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "") String seniority,
            @RequestParam(defaultValue = "") String workType,
            @RequestParam(defaultValue = "") String tag,
            @RequestParam(defaultValue = "") String preferredSeniority,
            @RequestParam(defaultValue = "") String preferredWorkType,
            @RequestParam(defaultValue = "") String preferredEmploymentType,
            @RequestParam(defaultValue = "") String preferredEmploymentSchedule,
            @RequestParam(defaultValue = "") String minimumSalary,
            @RequestParam(defaultValue = "") String postedWithinDays,
            @RequestParam(defaultValue = "") String sort
    ) {
        if (location == null || location.isBlank()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Location is required."));
        }

        JobSortOption sortOption;
        try {
            sortOption = JobSortOption.fromApiValue(sort);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(
                    "Unsupported sort option. Supported values: " + JobSortOption.supportedApiValues() + "."));
        }

        var criteria = new JobSearchCriteria(
                location.trim(), position.trim(), category, seniority, workType, tag,
                preferredSeniority, preferredWorkType, preferredEmploymentType,
                preferredEmploymentSchedule, minimumSalary, postedWithinDays, sortOption
        );

        try {
            List<JobSearchResult> results = jobSearchService.search(criteria).stream()
                    .map(JobSearchResult::from)
                    .toList();
            return ResponseEntity.ok(new JobSearchResponse(results));
        } catch (Exception e) {
            log.warn("Job search failed", e);
            return ResponseEntity.internalServerError()
                    .body(new ErrorResponse("Unable to fetch jobs right now. Please try again later."));
        }
    }
}
