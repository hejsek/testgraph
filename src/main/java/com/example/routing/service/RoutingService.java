package com.example.routing.service;

import com.example.routing.dto.RouteResponse;
import com.example.routing.exception.InvalidCountryException;
import com.example.routing.exception.RouteNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

@Service
public class RoutingService {

    private final CountryGraphService countryGraphService;

    public RoutingService(CountryGraphService countryGraphService) {
        this.countryGraphService = countryGraphService;
    }

    public RouteResponse findRoute(String origin, String destination) {
        String normalizedOrigin = origin.toUpperCase(Locale.ROOT);
        String normalizedDestination = destination.toUpperCase(Locale.ROOT);

        validateCountry(normalizedOrigin);
        validateCountry(normalizedDestination);

        if (normalizedOrigin.equals(normalizedDestination)) {
            return new RouteResponse(List.of(normalizedOrigin));
        }

        return new RouteResponse(calculateRoute(normalizedOrigin, normalizedDestination));
    }

    private void validateCountry(String countryCode) {
        if (!countryGraphService.exists(countryCode)) {
            throw new InvalidCountryException(countryCode);
        }
    }

    private List<String> calculateRoute(String origin, String destination) {
        Queue<String> countriesToVisit = new ArrayDeque<>();
        Set<String> visitedCountries = new HashSet<>();
        Map<String, String> previousCountry = new HashMap<>();
        Map<String, List<String>> graph = countryGraphService.getGraph();

        countriesToVisit.add(origin);
        visitedCountries.add(origin);

        while (!countriesToVisit.isEmpty()) {
            String currentCountry = countriesToVisit.remove();

            for (String neighbor : graph.getOrDefault(currentCountry, List.of())) {
                if (!visitedCountries.add(neighbor)) {
                    continue;
                }

                previousCountry.put(neighbor, currentCountry);

                if (neighbor.equals(destination)) {
                    LinkedList<String> route = new LinkedList<>();
                    String routeCountry = destination;

                    while (routeCountry != null) {
                        route.addFirst(routeCountry);
                        routeCountry = previousCountry.get(routeCountry);
                    }

                    return route;
                }

                countriesToVisit.add(neighbor);
            }
        }

        throw new RouteNotFoundException(
                "No land route found between " + origin + " and " + destination
        );
    }
}
