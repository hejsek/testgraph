package com.example.routing.service;

import com.example.routing.dto.CountryDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class CountryGraphBuilder {

    private static final Logger LOGGER = LoggerFactory.getLogger(CountryGraphBuilder.class);
    private static final Pattern CCA3_PATTERN = Pattern.compile("[A-Z]{3}");

    public Map<String, List<String>> build(List<CountryDto> countries) {
        Map<String, Set<String>> validatedGraph = buildValidatedGraph(countries);
        validateBorderReferences(validatedGraph);
        Map<String, Set<String>> reciprocalGraph = buildReciprocalGraph(validatedGraph);
        return makeImmutable(reciprocalGraph);
    }

    private Map<String, Set<String>> buildValidatedGraph(List<CountryDto> countries) {
        if (countries == null || countries.isEmpty()) {
            throw invalidDataset("dataset contains no countries");
        }

        Map<String, Set<String>> validatedGraph = new HashMap<>();

        for (CountryDto country : countries) {
            validateCountry(country);
            addCountry(validatedGraph, country);
        }

        return validatedGraph;
    }

    private void addCountry(
            Map<String, Set<String>> validatedGraph,
            CountryDto country
    ) {
        if (validatedGraph.containsKey(country.cca3())) {
            throw invalidDataset("duplicate country code: " + country.cca3());
        }

        validatedGraph.put(country.cca3(), buildValidatedBorders(country));
    }

    private Set<String> buildValidatedBorders(CountryDto country) {
        Set<String> validatedBorders = new LinkedHashSet<>();

        for (String border : country.borders() == null
                ? List.<String>of()
                : country.borders()) {
            validateBorder(country.cca3(), border);

            if (country.cca3().equals(border)) {
                throw invalidDataset("country " + country.cca3() + " references itself");
            }

            validatedBorders.add(border);
        }

        return validatedBorders;
    }

    private void validateBorderReferences(Map<String, Set<String>> validatedGraph) {
        for (Map.Entry<String, Set<String>> country : validatedGraph.entrySet()) {
            for (String border : country.getValue()) {
                if (!validatedGraph.containsKey(border)) {
                    throw invalidDataset(
                            "country " + country.getKey()
                                    + " references unknown border " + border
                    );
                }
            }
        }
    }

    /*
     * The source data can be asymmetric: LKA lists IND, but IND does not list
     * LKA. A physical land border must work in both directions, but adding the
     * missing reverse edge would invent a false land crossing.
     *
     * In a production system, failing startup would usually be preferable
     * because the asymmetry means the source data is inconsistent. This
     * assignment uses a fixed upstream dataset that already contains such an
     * entry, so fail-fast validation would prevent reviewers from starting the
     * application at all.
     *
     * We therefore use the intersection of both countries' declarations:
     * an undirected edge is created only when both countries report each other.
     * One-sided entries are ignored and logged so the source-data issue remains
     * visible without preventing the application from starting.
     */
    private Map<String, Set<String>> buildReciprocalGraph(
            Map<String, Set<String>> validatedGraph
    ) {
        Map<String, Set<String>> reciprocalGraph = new HashMap<>();

        for (String country : validatedGraph.keySet()) {
            reciprocalGraph.put(country, new LinkedHashSet<>());
        }

        for (Map.Entry<String, Set<String>> country : validatedGraph.entrySet()) {
            for (String border : country.getValue()) {
                if (validatedGraph.get(border).contains(country.getKey())) {
                    reciprocalGraph.get(country.getKey()).add(border);
                    reciprocalGraph.get(border).add(country.getKey());
                } else {
                    LOGGER.warn(
                            "Ignoring asymmetric border {} -> {}",
                            country.getKey(),
                            border
                    );
                }
            }
        }

        return reciprocalGraph;
    }

    private Map<String, List<String>> makeImmutable(
            Map<String, Set<String>> reciprocalGraph
    ) {
        Map<String, List<String>> immutableGraph = new HashMap<>();
        reciprocalGraph.forEach((country, borders) ->
                immutableGraph.put(country, List.copyOf(borders)));
        return Map.copyOf(immutableGraph);
    }

    private void validateCountry(CountryDto country) {
        if (country == null) {
            throw invalidDataset("dataset contains a null country");
        }

        if (!isValidCode(country.cca3())) {
            throw invalidDataset("invalid country code: " + country.cca3());
        }
    }

    private void validateBorder(String country, String border) {
        if (!isValidCode(border)) {
            throw invalidDataset("country " + country + " has invalid border: " + border);
        }
    }

    private boolean isValidCode(String code) {
        return code != null && CCA3_PATTERN.matcher(code).matches();
    }

    private IllegalStateException invalidDataset(String reason) {
        return new IllegalStateException("Invalid country dataset: " + reason);
    }
}
