package com.example.routing.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("countries")
public record CountriesProperties(
        String url,
        Duration connectTimeout,
        Duration readTimeout
) {
}
