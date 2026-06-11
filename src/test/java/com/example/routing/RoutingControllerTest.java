package com.example.routing;

import com.example.routing.service.CountryGraphService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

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
    void returnsShortestRouteBetweenDifferentCountries() throws Exception {
        when(countryGraphService.exists("CZE")).thenReturn(true);
        when(countryGraphService.exists("ITA")).thenReturn(true);
        when(countryGraphService.getGraph()).thenReturn(Map.of(
                "CZE", List.of("AUT"),
                "AUT", List.of("CZE", "ITA"),
                "ITA", List.of("AUT")
        ));

        mockMvc.perform(get("/routing/CZE/ITA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.route[0]").value("CZE"))
                .andExpect(jsonPath("$.route[1]").value("AUT"))
                .andExpect(jsonPath("$.route[2]").value("ITA"))
                .andExpect(jsonPath("$.route.length()").value(3));
    }

    @Test
    void returnsBadRequestWhenNoLandRouteExists() throws Exception {
        when(countryGraphService.exists("CZE")).thenReturn(true);
        when(countryGraphService.exists("ISL")).thenReturn(true);
        when(countryGraphService.getGraph()).thenReturn(Map.of(
                "CZE", List.of("AUT"),
                "AUT", List.of("CZE"),
                "ISL", List.of()
        ));

        mockMvc.perform(get("/routing/CZE/ISL"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("No land route found between CZE and ISL"));
    }
}
