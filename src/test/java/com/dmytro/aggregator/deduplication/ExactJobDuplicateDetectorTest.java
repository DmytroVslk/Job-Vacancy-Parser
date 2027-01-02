package com.dmytro.aggregator.deduplication;

import com.dmytro.aggregator.domain.JobPosting;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExactJobDuplicateDetectorTest {

    private final ExactJobDuplicateDetector detector = new ExactJobDuplicateDetector();

    @Test
    void removesSameJobWhenOneLocationHasRegionSuffix() {
        var adzunaJob = job("Java Developer", "Acme", "Chicago", "https://adzuna.example/1");
        var joobleJob = job("Java Developer", "Acme", "Chicago, IL", "https://jooble.example/1");

        var result = detector.removeDuplicates(List.of(adzunaJob, joobleJob));

        assertThat(result).containsExactly(adzunaJob);
    }

    @Test
    void keepsSameJobInDifferentCities() {
        var chicagoJob = job("Java Developer", "Acme", "Chicago, IL", "https://example/1");
        var dallasJob = job("Java Developer", "Acme", "Dallas, TX", "https://example/2");

        var result = detector.removeDuplicates(List.of(chicagoJob, dallasJob));

        assertThat(result).containsExactly(chicagoJob, dallasJob);
    }

    @Test
    void keepsJobsWithoutCityBeforeComma() {
        var first = job("Java Developer", "Acme", ", IL", "https://example/1");
        var second = job("Java Developer", "Acme", ", IL", "https://example/2");

        var result = detector.removeDuplicates(List.of(first, second));

        assertThat(result).containsExactly(first, second);
    }

    @Test
    void keepsFirstOfDuplicateJobs() {
        var moreRelevant = job("Java Developer", "Acme", "Chicago, IL", "https://example/top");
        var lessRelevant = job("java developer", "ACME", "chicago", "https://example/bottom");

        var result = detector.removeDuplicates(List.of(moreRelevant, lessRelevant));

        assertThat(result).containsExactly(moreRelevant);
    }

    private JobPosting job(String title, String company, String city, String url) {
        return new JobPosting(
                title,
                city,
                company,
                "example.com",  // websiteName
                "Test",         // source
                url,
                null,           // salary
                null,           // postedDate
                "",             // description
                "",             // category
                null,           // seniority: the record turns null into UNKNOWN
                null,           // workType: the record turns null into UNKNOWN
                "",             // employmentType
                "",             // employmentSchedule
                true,           // techRelated
                List.of()       // tags
        );
    }
}
