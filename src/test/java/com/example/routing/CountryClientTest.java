package com.example.routing;

import com.example.routing.client.CountryClient;
import com.example.routing.dto.CountryDto;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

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
            CountryClient countryClient = new CountryClient(url);

            assertThat(countryClient.loadCountries())
                    .containsExactly(new CountryDto("CZE", List.of("AUT", "DEU")));
        } finally {
            server.stop(0);
        }
    }
}
