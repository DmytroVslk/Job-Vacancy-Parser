package com.dmytro.aggregator.search;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.dmytro.aggregator.classification.JobSeniorityClassifier;
import com.dmytro.aggregator.classification.JobTagClassifier;
import com.dmytro.aggregator.classification.JobTechScopeClassifier;
import com.dmytro.aggregator.classification.JobWorkTypeClassifier;
import com.dmytro.aggregator.domain.JobPosting;
import com.dmytro.aggregator.domain.JobPosting.JobTag;
import com.dmytro.aggregator.domain.JobPosting.Seniority;
import com.dmytro.aggregator.domain.JobPosting.WorkType;
import org.springframework.stereotype.Component;

import com.dmytro.aggregator.provider.ExternalJobSearch.ProviderJobs;

@Component
public class JobProcessor {

    private final JobSeniorityClassifier seniorityClassifier = new JobSeniorityClassifier();
    private final JobWorkTypeClassifier workTypeClassifier = new JobWorkTypeClassifier();
    private final JobTechScopeClassifier techScopeClassifier = new JobTechScopeClassifier();
    private final JobTagClassifier tagClassifier = new JobTagClassifier();

    List<JobPosting> process(List<ProviderJobs> batches, JobSearchCriteria criteria) {
        var jobs = new ArrayList<JobPosting>();
        for (var batch : batches) {
            for (var job : batch.jobs()) {
                if (!hasTitle(job) || !techScopeClassifier.isTechRelated(job)) {
                    continue;
                }

                // Check provider data before scanning the text for seniority and work type.
                if (!matchesProviderFields(job, criteria)) {
                    continue;
                }

                var classified = classifyJob(batch.source(), job);
                if (matchesClassification(classified, criteria)) {
                    jobs.add(classified);
                }
            }
        }
        return jobs;
    }

    private boolean hasTitle(JobPosting job) {
        return job != null && job.title() != null && !job.title().isBlank();
    }

    private boolean matchesProviderFields(JobPosting job, JobSearchCriteria criteria) {
        return matchesMinimumSalary(job, criteria.minimumSalary())
                && matchesPostedWithinDays(job, criteria.postedWithinDays())
                && matchesPartialValue(job.category(), criteria.category())
                && matchesPosition(job, criteria.position());
    }

    private JobPosting classifyJob(String source, JobPosting job) {
        var seniority = seniorityClassifier.classify(job);
        var workType = workTypeClassifier.classify(job);

        // Every job here passed the IT check.
        var tags = tagClassifier.classify(true, seniority, workType);
        return job.withClassification(source, seniority, workType, true, tags);
    }

    private boolean matchesClassification(JobPosting job, JobSearchCriteria criteria) {
        return matchesValue(job.seniority() == Seniority.UNKNOWN ? "" : job.seniority().name(), criteria.seniority())
                && matchesValue(job.workType() == WorkType.UNKNOWN ? "" : job.workType().name(), criteria.workType())
                && matchesTag(job, criteria.tag());
    }

    private boolean matchesPosition(JobPosting job, String searchQuery) {
        if (searchQuery.isEmpty()) {
            return true;
        }

        String searchableText = normalize(job.title())
                + " " + normalize(job.description())
                + " " + normalize(job.category());

        for (String keyword : normalize(searchQuery).split("\\s+")) {
            if (!keyword.isBlank() && !searchableText.contains(keyword)) {
                return false;
            }
        }
        return true;
    }

    private boolean matchesPartialValue(String value, String criterion) {
        return criterion.isEmpty() || normalize(value).contains(normalize(criterion));
    }

    private boolean matchesValue(String value, String criterion) {
        return criterion.isEmpty() || normalize(value).equals(normalize(criterion));
    }

    private boolean matchesTag(JobPosting job, String tag) {
        if (tag.isEmpty()) {
            return true;
        }
        String normalizedTag = normalize(tag);
        for (JobTag jobTag : job.tags()) {
            if (normalize(jobTag.name()).equals(normalizedTag)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesMinimumSalary(JobPosting job, String minimumSalary) {
        if (minimumSalary.isEmpty()) {
            return true;
        }

        BigDecimal salaryAmount = job.salary() == null ? null : job.salary().maximumAmount();
        if (salaryAmount == null) {
            return false;
        }

        if ("available".equals(normalize(minimumSalary))) {
            return true;
        }

        try {
            return salaryAmount.compareTo(new BigDecimal(minimumSalary.trim())) >= 0;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private boolean matchesPostedWithinDays(JobPosting job, String postedWithinDays) {
        if (postedWithinDays.isEmpty()) {
            return true;
        }

        Instant postedDate = job.postedDate();
        if (postedDate == null) {
            return false;
        }

        try {
            int days = Integer.parseInt(postedWithinDays);
            Instant earliestAllowedDate = Instant.now().minus(days, ChronoUnit.DAYS);
            return !postedDate.isBefore(earliestAllowedDate);
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}
