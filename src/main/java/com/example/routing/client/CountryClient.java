package com.example.routing.client;

import com.example.routing.config.CountriesProperties;
import com.example.routing.dto.CountryDto;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.List;

@Component
public class CountryClient {

    private final RestClient restClient;
    private final JsonMapper jsonMapper;
    private final CountriesProperties properties;

    public CountryClient(
            @Qualifier("countryRestClient") RestClient restClient,
            @Qualifier("countryJsonMapper") JsonMapper jsonMapper,
            CountriesProperties properties
    ) {
        this.restClient = restClient;
        this.jsonMapper = jsonMapper;
        this.properties = properties;
    }

    public List<CountryDto> loadCountries() {
        // The source returns JSON with Content-Type: text/plain. Spring's default
        // JSON message converter does not support that media type, so direct binding
        // to CountryDto[] would fail. Read the body as text and parse it explicitly.
        String responseBody = restClient.get()
                .uri(properties.url())
                .retrieve()
                .body(String.class);

        if (responseBody == null || responseBody.isBlank()) {
            throw new IllegalStateException("Country data response was empty");
        }

        CountryDto[] countries = jsonMapper.readValue(responseBody, CountryDto[].class);
        if (countries.length == 0) {
            throw new IllegalStateException("Country data response contained no countries");
        }

        return Arrays.asList(countries);
    }
}
