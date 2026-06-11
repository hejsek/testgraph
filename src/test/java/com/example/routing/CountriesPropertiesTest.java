package com.example.routing;

import com.example.routing.config.CountriesProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CountriesPropertiesTest {

    @Test
    void bindsCountrySourceConfiguration() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource(
                "test",
                Map.of(
                        "countries.url", "https://example.com/countries.json",
                        "countries.connect-timeout", "2s",
                        "countries.read-timeout", "7s"
                )
        ));

        CountriesProperties properties = new Binder(
                ConfigurationPropertySources.get(environment)
        )
                .bind("countries", Bindable.of(CountriesProperties.class))
                .orElseThrow(() -> new AssertionError("countries properties were not bound"));

        assertThat(properties.url()).isEqualTo("https://example.com/countries.json");
        assertThat(properties.connectTimeout()).isEqualTo(Duration.ofSeconds(2));
        assertThat(properties.readTimeout()).isEqualTo(Duration.ofSeconds(7));
    }
}
