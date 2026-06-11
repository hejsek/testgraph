package com.example.routing.service;

import com.example.routing.client.CountryClient;
import com.example.routing.dto.CountryDto;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CountryGraphService {

    private final CountryClient countryClient;
    private Map<String, List<String>> graph = Map.of();

    public CountryGraphService(CountryClient countryClient) {
        this.countryClient = countryClient;
    }

    @PostConstruct
    private void initialize() {
        Map<String, List<String>> loadedGraph = new HashMap<>();

        for (CountryDto country : countryClient.loadCountries()) {
            List<String> borders = country.borders() == null
                    ? List.of()
                    : List.copyOf(country.borders());
            loadedGraph.put(country.cca3(), borders);
        }

        graph = Map.copyOf(loadedGraph);
    }

    public Map<String, List<String>> getGraph() {
        return graph;
    }

    public boolean exists(String cca3) {
        return graph.containsKey(cca3);
    }
}
