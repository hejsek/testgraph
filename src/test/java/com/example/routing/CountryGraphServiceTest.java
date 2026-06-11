package com.example.routing;

import com.example.routing.client.CountryClient;
import com.example.routing.dto.CountryDto;
import com.example.routing.service.CountryGraphBuilder;
import com.example.routing.service.CountryGraphService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CountryGraphServiceTest {

    @Test
    void loadsCountriesIntoAnImmutableGraphOnce() {
        CountryClient countryClient = mock(CountryClient.class);
        when(countryClient.loadCountries()).thenReturn(List.of(
                new CountryDto("CZE", List.of("AUT", "DEU")),
                new CountryDto("AUT", List.of("CZE", "ITA")),
                new CountryDto("DEU", List.of("CZE")),
                new CountryDto("ITA", List.of("AUT")),
                new CountryDto("ISL", null)
        ));
        CountryGraphService service = new CountryGraphService(
                countryClient,
                new CountryGraphBuilder()
        );

        ReflectionTestUtils.invokeMethod(service, "initialize");

        assertThat(service.getGraph()).containsExactlyInAnyOrderEntriesOf(Map.of(
                "CZE", List.of("AUT", "DEU"),
                "AUT", List.of("CZE", "ITA"),
                "DEU", List.of("CZE"),
                "ITA", List.of("AUT"),
                "ISL", List.of()
        ));
        assertThat(service.exists("CZE")).isTrue();
        assertThat(service.exists("USA")).isFalse();
        assertThatThrownBy(() -> service.getGraph().put("USA", List.of()))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> service.getGraph().get("CZE").add("SVK"))
                .isInstanceOf(UnsupportedOperationException.class);
        verify(countryClient, times(1)).loadCountries();
    }
}
