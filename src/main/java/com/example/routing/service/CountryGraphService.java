package com.example.routing.service;

import com.example.routing.client.CountryClient;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class CountryGraphService {

    private final CountryClient countryClient;
    private final CountryGraphBuilder countryGraphBuilder;
    private Map<String, List<String>> graph = Map.of();

    public CountryGraphService(
            CountryClient countryClient,
            CountryGraphBuilder countryGraphBuilder
    ) {
        this.countryClient = countryClient;
        this.countryGraphBuilder = countryGraphBuilder;
    }

    @PostConstruct
    private void initialize() {
        graph = countryGraphBuilder.build(countryClient.loadCountries());
    }

    public Map<String, List<String>> getGraph() {
        return graph;
    }

    public boolean exists(String cca3) {
        return graph.containsKey(cca3);
    }
}
