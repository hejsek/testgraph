package com.example.routing;

import com.example.routing.dto.CountryDto;
import com.example.routing.service.CountryGraphBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CountryGraphBuilderTest {

    private final CountryGraphBuilder builder = new CountryGraphBuilder();

    @Test
    void buildsImmutableGraphAndRemovesDuplicateBorders() {
        Map<String, List<String>> graph = builder.build(List.of(
                new CountryDto("CZE", List.of("AUT", "AUT", "DEU")),
                new CountryDto("AUT", List.of("CZE")),
                new CountryDto("DEU", List.of("CZE"))
        ));

        assertThat(graph).containsExactlyInAnyOrderEntriesOf(Map.of(
                "CZE", List.of("AUT", "DEU"),
                "AUT", List.of("CZE"),
                "DEU", List.of("CZE")
        ));
        assertThatThrownBy(() -> graph.put("USA", List.of()))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> graph.get("CZE").add("SVK"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void treatsNullBordersAsEmpty() {
        assertThat(builder.build(List.of(new CountryDto("ISL", null))))
                .containsEntry("ISL", List.of());
    }

    @Test
    void includesOnlyReciprocalBordersAsUndirectedEdges() {
        Map<String, List<String>> graph = builder.build(List.of(
                new CountryDto("CZE", List.of("AUT")),
                new CountryDto("AUT", List.of("CZE", "ITA")),
                new CountryDto("ITA", List.of())
        ));

        assertThat(graph).containsExactlyInAnyOrderEntriesOf(Map.of(
                "CZE", List.of("AUT"),
                "AUT", List.of("CZE"),
                "ITA", List.of()
        ));
    }

    @Test
    void rejectsNullCountryList() {
        assertInvalidDataset(null, "dataset contains no countries");
    }

    @Test
    void rejectsEmptyCountryList() {
        assertInvalidDataset(List.of(), "dataset contains no countries");
    }

    @Test
    void rejectsNullCountryRecord() {
        assertInvalidDataset(
                java.util.Arrays.asList(new CountryDto("CZE", List.of()), null),
                "dataset contains a null country"
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "cz", "CZE1"})
    void rejectsMalformedCountryCode(String countryCode) {
        assertInvalidDataset(
                List.of(new CountryDto(countryCode, List.of())),
                "invalid country code: " + countryCode
        );
    }

    @Test
    void rejectsDuplicateCountryCode() {
        assertInvalidDataset(
                List.of(
                        new CountryDto("CZE", List.of()),
                        new CountryDto("CZE", List.of())
                ),
                "duplicate country code: CZE"
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "at", "AUT1"})
    void rejectsMalformedBorderCode(String borderCode) {
        assertInvalidDataset(
                java.util.Arrays.asList(
                        new CountryDto("CZE", java.util.Arrays.asList(borderCode))
                ),
                "country CZE has invalid border: " + borderCode
        );
    }

    @Test
    void rejectsSelfBorder() {
        assertInvalidDataset(
                List.of(new CountryDto("CZE", List.of("CZE"))),
                "country CZE references itself"
        );
    }

    @Test
    void rejectsUnknownBorderReference() {
        assertInvalidDataset(
                List.of(new CountryDto("CZE", List.of("AUT"))),
                "country CZE references unknown border AUT"
        );
    }

    private void assertInvalidDataset(List<CountryDto> countries, String reason) {
        assertThatThrownBy(() -> builder.build(countries))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Invalid country dataset: " + reason);
    }
}
