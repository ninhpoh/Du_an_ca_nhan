package com.backend.place.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;

import com.backend.common.exception.GeocodingException;
import com.backend.place.config.StadiaGeocodingProperties;
import com.backend.place.dto.PlaceSearchResultDto;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class StadiaGeocodingClientTest {

    private static final String TEST_API_KEY = "test-stadia-secret-key";

    private MockRestServiceServer mockServer;
    private StadiaGeocodingClient client;

    @BeforeEach
    void setUp() {
        StadiaGeocodingProperties properties = new StadiaGeocodingProperties();
        properties.setBaseUrl("https://api.stadiamaps.com");
        properties.setApiKey(TEST_API_KEY);
        properties.setMaxRetries(2);
        properties.setRetryBackoffMs(0L);
        properties.setCacheTtlSeconds(300L);
        properties.setCacheMaxSize(100);

        RestClient.Builder builder = RestClient.builder().baseUrl(properties.getBaseUrl());
        mockServer = MockRestServiceServer.bindTo(builder).build();
        client = new StadiaGeocodingClient(builder.build(), properties);
    }

    @Test
    void shouldReturnMappedPlacesAndUseCacheOnSubsequentCall() {
        String geoJson = """
                {
                  "type": "FeatureCollection",
                  "features": [
                    {
                      "type": "Feature",
                      "geometry": { "type": "Point", "coordinates": [108.2275, 16.0611] },
                      "properties": {
                        "name": "Cầu Rồng",
                        "label": "Cầu Rồng, Hải Châu, Đà Nẵng, Việt Nam"
                      }
                    }
                  ]
                }
                """;

        mockServer.expect(once(), requestTo(containsString("/geocoding/v1/search")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("text", "C%E1%BA%A7u%20R%E1%BB%93ng"))
                .andExpect(queryParam("boundary.country", "VN"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Stadia-Auth " + TEST_API_KEY))
                .andRespond(withSuccess(geoJson, MediaType.APPLICATION_JSON));

        List<PlaceSearchResultDto> first = client.search("  Cầu Rồng  ");
        List<PlaceSearchResultDto> second = client.search("cầu rồng");

        mockServer.verify();
        assertThat(first).hasSize(1);
        assertThat(first.getFirst().name()).isEqualTo("Cầu Rồng");
        assertThat(first.getFirst().address()).isEqualTo("Cầu Rồng, Hải Châu, Đà Nẵng, Việt Nam");
        assertThat(first.getFirst().lat()).isEqualTo(16.0611);
        assertThat(first.getFirst().lng()).isEqualTo(108.2275);
        assertThat(second).isEqualTo(first);
    }

    @Test
    void shouldReturnEmptyListWhenStadiaReturnsNoFeatures() {
        String emptyGeoJson = """
                {
                  "type": "FeatureCollection",
                  "features": []
                }
                """;

        mockServer.expect(once(), requestTo(containsString("/geocoding/v1/search")))
                .andRespond(withSuccess(emptyGeoJson, MediaType.APPLICATION_JSON));

        List<PlaceSearchResultDto> results = client.search("Dia diem khong ton tai");

        mockServer.verify();
        assertThat(results).isEmpty();
    }

    @Test
    void shouldRetryAndThrowGeocodingExceptionOn429WithoutLeakingKey() {
        mockServer.expect(times(3), requestTo(containsString("/geocoding/v1/search")))
                .andRespond(withTooManyRequests());

        assertThatThrownBy(() -> client.search("Đà Nẵng"))
                .isInstanceOf(GeocodingException.class)
                .satisfies(ex -> {
                    GeocodingException geocodingEx = (GeocodingException) ex;
                    assertThat(geocodingEx.getErrorCode()).isEqualTo("ERR-007");
                    assertThat(geocodingEx.getHttpStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                    assertThat(geocodingEx.getMessage()).doesNotContain(TEST_API_KEY);
                });

        mockServer.verify();
    }

    @Test
    void shouldRetryAndThrowGatewayTimeoutOnTimeoutError() {
        mockServer.expect(times(3), requestTo(containsString("/geocoding/v1/search")))
                .andRespond(request -> {
                    throw new SocketTimeoutException("Read timed out");
                });

        assertThatThrownBy(() -> client.search("Hội An"))
                .isInstanceOf(GeocodingException.class)
                .satisfies(ex -> {
                    GeocodingException geocodingEx = (GeocodingException) ex;
                    assertThat(geocodingEx.getErrorCode()).isEqualTo("ERR-007");
                    assertThat(geocodingEx.getHttpStatus()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT);
                    assertThat(geocodingEx.getMessage()).doesNotContain(TEST_API_KEY);
                });

        mockServer.verify();
    }

    @Test
    void shouldThrowServiceUnavailableWhenNetworkFails() {
        mockServer.expect(times(3), requestTo(containsString("/geocoding/v1/search")))
                .andRespond(request -> {
                    throw new IOException("Connection reset");
                });

        assertThatThrownBy(() -> client.search("Huế"))
                .isInstanceOf(GeocodingException.class)
                .satisfies(ex -> {
                    GeocodingException geocodingEx = (GeocodingException) ex;
                    assertThat(geocodingEx.getErrorCode()).isEqualTo("ERR-007");
                    assertThat(geocodingEx.getHttpStatus()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT);
                });

        mockServer.verify();
    }
}
