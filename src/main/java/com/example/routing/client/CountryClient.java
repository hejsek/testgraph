package com.example.routing.client;

import com.example.routing.dto.CountryDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.List;

@Component
public class CountryClient {

    private final RestClient restClient;
    private final JsonMapper jsonMapper;
    private final String countriesUrl;

    public CountryClient(@Value("${countries.url}") String countriesUrl) {
        this.restClient = RestClient.create();
        this.jsonMapper = JsonMapper.builder()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
        this.countriesUrl = countriesUrl;
    }

    public List<CountryDto> loadCountries() {
        String responseBody = restClient.get()
                .uri(countriesUrl)
                .retrieve()
                .body(String.class);

        if (responseBody == null || responseBody.isBlank()) {
            throw new IllegalStateException("Country data response was empty");
        }

        CountryDto[] countries = jsonMapper.readValue(responseBody, CountryDto[].class);
        return Arrays.asList(countries);
    }
}
