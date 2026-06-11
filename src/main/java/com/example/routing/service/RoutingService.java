package com.example.routing.service;

import com.example.routing.dto.RouteResponse;
import com.example.routing.exception.InvalidCountryException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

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
        // TODO: Implement BFS route calculation later.
        throw new UnsupportedOperationException("Route calculation is not implemented yet");
    }
}
