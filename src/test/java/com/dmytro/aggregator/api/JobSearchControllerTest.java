package com.dmytro.aggregator.api;

import com.dmytro.aggregator.search.DefaultJobSearchService;
import org.junit.jupiter.api.Test;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.verifyNoInteractions;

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
}
