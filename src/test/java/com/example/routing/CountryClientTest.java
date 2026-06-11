package com.example.routing;

import com.example.routing.client.CountryClient;
import com.example.routing.config.CountriesProperties;
import com.example.routing.config.CountryClientConfiguration;
import com.example.routing.dto.CountryDto;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.core.JacksonException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CountryClientTest {

    @Test
    void loadsJsonWhenSourceUsesTextPlainContentType() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        byte[] response = """
                [
                  {
                    "cca3": "CZE",
                    "borders": ["AUT", "DEU"],
                    "name": {"common": "Czechia"}
                  }
                ]
                """.getBytes(StandardCharsets.UTF_8);
        server.createContext("/countries.json", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();

        try {
            String url = "http://localhost:" + server.getAddress().getPort() + "/countries.json";
            CountryClient countryClient = clientFor(
                    url,
                    Duration.ofSeconds(1),
                    Duration.ofSeconds(1)
            );

            assertThat(countryClient.loadCountries())
                    .containsExactly(new CountryDto("CZE", List.of("AUT", "DEU")));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void failsWhenCountrySourceExceedsReadTimeout() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/countries.json", exchange -> {
            try {
                Thread.sleep(500);
                exchange.sendResponseHeaders(200, 0);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        server.start();

        try {
            String url = "http://localhost:" + server.getAddress().getPort() + "/countries.json";
            CountryClient countryClient = clientFor(
                    url,
                    Duration.ofSeconds(1),
                    Duration.ofMillis(50)
            );

            assertThatThrownBy(countryClient::loadCountries)
                    .isInstanceOf(ResourceAccessException.class)
                    .hasRootCauseInstanceOf(SocketTimeoutException.class);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsEmptyResponseBody() throws IOException {
        HttpServer server = startServer(200, "");

        try {
            assertThatThrownBy(clientFor(server)::loadCountries)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Country data response was empty");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsEmptyCountryArray() throws IOException {
        HttpServer server = startServer(200, "[]");

        try {
            assertThatThrownBy(clientFor(server)::loadCountries)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Country data response contained no countries");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void propagatesInvalidJsonAsDeserializationFailure() throws IOException {
        HttpServer server = startServer(200, "not-json");

        try {
            assertThatThrownBy(clientFor(server)::loadCountries)
                    .isInstanceOf(JacksonException.class);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void propagatesHttpServerErrors() throws IOException {
        HttpServer server = startServer(500, "upstream failure");

        try {
            assertThatThrownBy(clientFor(server)::loadCountries)
                    .isInstanceOf(HttpServerErrorException.InternalServerError.class);
        } finally {
            server.stop(0);
        }
    }

    private HttpServer startServer(int status, String responseBody) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        byte[] response = responseBody.getBytes(StandardCharsets.UTF_8);
        server.createContext("/countries.json", exchange -> {
            exchange.sendResponseHeaders(status, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        return server;
    }

    private CountryClient clientFor(HttpServer server) {
        String url = "http://localhost:" + server.getAddress().getPort() + "/countries.json";
        return clientFor(url, Duration.ofSeconds(1), Duration.ofSeconds(1));
    }

    private CountryClient clientFor(
            String url,
            Duration connectTimeout,
            Duration readTimeout
    ) {
        CountriesProperties properties =
                new CountriesProperties(url, connectTimeout, readTimeout);
        CountryClientConfiguration configuration = new CountryClientConfiguration();
        RestClient restClient = configuration.countryRestClient(properties);
        JsonMapper jsonMapper = configuration.countryJsonMapper();

        assertThat(jsonMapper.isEnabled(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES))
                .isFalse();

        return new CountryClient(restClient, jsonMapper, properties);
    }
}
