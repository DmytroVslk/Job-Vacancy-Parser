package com.dmytro.aggregator.domain;

import java.time.Instant;
import java.util.List;

public record JobPosting(
        String title,
        String city,
        String companyName,
        String websiteName,
        String source,
        String url,
        JobSalary salary,
        Instant postedDate,
        String description,
        String category,
        Seniority seniority,
        WorkType workType,
        String employmentType,
        String employmentSchedule,
        boolean techRelated,
        List<JobTag> tags
) {
    public enum Seniority {
        INTERNSHIP,
        JUNIOR,
        MID,
        SENIOR,
        LEAD,
        UNKNOWN
    }

    public enum WorkType {
        REMOTE,
        HYBRID,
        ONSITE,
        UNKNOWN
    }

    public enum JobTag {
        TECH,
        INTERNSHIP,
        JUNIOR,
        MID,
        SENIOR,
        LEAD,
        REMOTE,
        HYBRID,
        ONSITE
    }

    public JobPosting {
        seniority = seniority == null ? Seniority.UNKNOWN : seniority;
        workType = workType == null ? WorkType.UNKNOWN : workType;
        tags = tags == null ? List.of() : List.copyOf(tags);
    }

    public JobPosting withClassification(
            String source,
            Seniority seniority,
            WorkType workType,
            boolean techRelated,
            List<JobTag> tags
    ) {
        return new JobPosting(
                title,
                city,
                companyName,
                websiteName,
                source,
                url,
                salary,
                postedDate,
                description,
                category,
                seniority,
                workType,
                employmentType,
                employmentSchedule,
                techRelated,
                tags
        );
    }
}
