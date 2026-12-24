package com.backend.place.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "stadia.geocoding")
public class StadiaGeocodingProperties {

    private String baseUrl = "https://api.stadiamaps.com";
    private String apiKey = "";
    private int connectTimeoutMs = 2000;
    private int readTimeoutMs = 3000;
    private int maxRetries = 2;
    private long retryBackoffMs = 200L;
    private long cacheTtlSeconds = 300L;
    private int cacheMaxSize = 500;
    private double verificationThresholdKm = 2.0;
}
