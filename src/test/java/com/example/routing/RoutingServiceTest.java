package com.example.routing;

import com.example.routing.dto.RouteResponse;
import com.example.routing.exception.RouteNotFoundException;
import com.example.routing.service.CountryGraphService;
import com.example.routing.service.RoutingService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RoutingServiceTest {

    private final CountryGraphService countryGraphService = mock(CountryGraphService.class);
    private final RoutingService routingService = new RoutingService(countryGraphService);

    @Test
    void returnsDirectRouteIncludingOriginAndDestination() {
        givenCountriesExist("CZE", "AUT");
        when(countryGraphService.getGraph()).thenReturn(Map.of(
                "CZE", List.of("AUT"),
                "AUT", List.of("CZE")
        ));

        RouteResponse response = routingService.findRoute("CZE", "AUT");

        assertThat(response.route()).containsExactly("CZE", "AUT");
    }

    @Test
    void handlesCyclesAndUsesNeighborOrderForCompetingShortestRoutes() {
        givenCountriesExist("AAA", "DDD");
        when(countryGraphService.getGraph()).thenReturn(Map.of(
                "AAA", List.of("BBB", "CCC"),
                "BBB", List.of("AAA", "DDD"),
                "CCC", List.of("AAA", "DDD"),
                "DDD", List.of("BBB", "CCC")
        ));

        RouteResponse response = routingService.findRoute("AAA", "DDD");

        assertThat(response.route()).containsExactly("AAA", "BBB", "DDD");
    }

    @Test
    void throwsRouteNotFoundWhenDestinationIsDisconnected() {
        givenCountriesExist("CZE", "ISL");
        when(countryGraphService.getGraph()).thenReturn(Map.of(
                "CZE", List.of("AUT"),
                "AUT", List.of("CZE"),
                "ISL", List.of()
        ));

        assertThatThrownBy(() -> routingService.findRoute("CZE", "ISL"))
                .isInstanceOf(RouteNotFoundException.class)
                .hasMessage("No land route found between CZE and ISL");
    }

    private void givenCountriesExist(String... countryCodes) {
        for (String countryCode : countryCodes) {
            when(countryGraphService.exists(countryCode)).thenReturn(true);
        }
    }
}
