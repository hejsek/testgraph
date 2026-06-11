package com.example.routing;

import com.example.routing.service.CountryGraphService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RoutingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CountryGraphService countryGraphService;

    @Test
    void contextLoads() {
    }

    @Test
    void returnsBadRequestWhenOriginDoesNotExist() throws Exception {
        when(countryGraphService.exists("XXX")).thenReturn(false);

        mockMvc.perform(get("/routing/xxx/CZE"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.message").value("Unknown country code: XXX"));
    }

    @Test
    void returnsSingleCountryRouteForSameOriginAndDestination() throws Exception {
        when(countryGraphService.exists("CZE")).thenReturn(true);

        mockMvc.perform(get("/routing/cze/CzE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.route[0]").value("CZE"))
                .andExpect(jsonPath("$.route.length()").value(1));
    }

    @Test
    void returnsBadRequestWhileRouteCalculationIsNotImplemented() throws Exception {
        when(countryGraphService.exists("CZE")).thenReturn(true);
        when(countryGraphService.exists("ITA")).thenReturn(true);

        mockMvc.perform(get("/routing/CZE/ITA"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Route calculation is not implemented yet"));
    }
}
