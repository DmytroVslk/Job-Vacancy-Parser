package com.dmytro.aggregator.api;

import com.dmytro.aggregator.domain.JobPosting;
import com.dmytro.aggregator.domain.JobSalary;
import com.dmytro.aggregator.search.DefaultJobSearchService;
import com.dmytro.aggregator.search.JobSearchCriteria;
import com.dmytro.aggregator.search.JobSortOption;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(JobSearchController.class)
class JobSearchControllerTest {

    @Autowired MockMvc mockMvc;                     //fake browser: sends HTTP requests without a real server
    @MockitoBean DefaultJobSearchService service;   //mock instead of real service

    @Test
    void returnsBadRequestWhenLocationIsMissing() throws Exception {
        mockMvc.perform(get("/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Location is required."));
        verifyNoInteractions(service);              //ensure the service was not called since location is missing
    }

    @Test
    void returnsBadRequestWhenLocationIsBlank() throws Exception {
        mockMvc.perform(get("/search").param("location", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Location is required."));
        verifyNoInteractions(service);
    }

    @Test
    void returnsBadRequestWhenSortIsUnsupported() throws Exception {
        mockMvc.perform(get("/search").param("location", "Rivne").param("sort", "price"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unsupported sort option. Supported values: relevance, newest, salary, company."));
        verifyNoInteractions(service);
    }

    @Test
    void returnsJobsWhenSearchSucceeds() throws Exception {
        when(service.search(any())).thenReturn(List.of(job()));

        mockMvc.perform(get("/search").param("location", "Rivne"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobs.length()").value(1))
                .andExpect(jsonPath("$.jobs[0].title").value("Java Developer"))
                .andExpect(jsonPath("$.jobs[0].company").value("Acme"))
                .andExpect(jsonPath("$.jobs[0].location").value("Rivne"))
                .andExpect(jsonPath("$.jobs[0].url").value("https://example.com/jobs/1"))
                .andExpect(jsonPath("$.jobs[0].website").value("Djinni"))
                .andExpect(jsonPath("$.jobs[0].source").value("djinni-api"))
                .andExpect(jsonPath("$.jobs[0].salary").value("$2000-3000"))
                .andExpect(jsonPath("$.warnings").isEmpty());
    }

    @Test
    void returnsEmptyListsWhenNoJobsFound() throws Exception {
        when(service.search(any())).thenReturn(List.of());

        mockMvc.perform(get("/search").param("location", "Rivne"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobs").isArray())
                .andExpect(jsonPath("$.jobs").isEmpty())
                .andExpect(jsonPath("$.warnings").isArray())
                .andExpect(jsonPath("$.warnings").isEmpty());
    }

    @Test
    void returnsInternalServerErrorWithoutLeakingExceptionMessage() throws Exception {
        when(service.search(any())).thenThrow(new RuntimeException("boom"));

        mockMvc.perform(get("/search").param("location", "Rivne"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Unable to fetch jobs right now. Please try again later."))
                .andExpect(content().string(not(containsString("boom"))));
    }

    @Test
    void passesTrimmedCriteriaWithDefaultSortToService() throws Exception {
        mockMvc.perform(get("/search")
                        .param("location", "  Rivne  ")
                        .param("position", "  Java  "))
                .andExpect(status().isOk());

        ArgumentCaptor<JobSearchCriteria> captor = ArgumentCaptor.forClass(JobSearchCriteria.class);
        verify(service).search(captor.capture());
        JobSearchCriteria criteria = captor.getValue();

        assertThat(criteria.location()).isEqualTo("Rivne");
        assertThat(criteria.position()).isEqualTo("Java");
        assertThat(criteria.sortOption()).isEqualTo(JobSortOption.RELEVANCE);
    }

    private static JobPosting job() {
        return new JobPosting(
                "Java Developer",                                      // title
                "Rivne",                                               // city         -> JSON "location"
                "Acme",                                                // companyName  -> JSON "company"
                "Djinni",                                              // websiteName  -> JSON "website"
                "djinni-api",                                          // source
                "https://example.com/jobs/1",                          // url
                new JobSalary(null, null, null, null, "$2000-3000"),   // salary
                null,                                                  // postedDate
                null,                                                  // description
                null,                                                  // category
                null,                                                  // seniority
                null,                                                  // workType
                null,                                                  // employmentType
                null,                                                  // employmentSchedule
                false,                                                 // techRelated
                List.of()                                              // tags
        );
    }
}