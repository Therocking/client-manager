package com.example.users.infrastructure.external;

import com.example.users.domain.gateway.ExternalServiceException;
import com.example.users.domain.gateway.PostalCodeGateway;
import com.example.users.domain.model.PostalCode;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Component
public class ZippopotamPostalCodeGateway implements PostalCodeGateway, AutoCloseable {

    private final Client client = ClientBuilder.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build();
    private final String baseUrl;

    public ZippopotamPostalCodeGateway(@Value("${external.postal-code.url}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    @Override
    public Optional<PostalCode> find(String countryCode, String postalCode) {
        try (Response response = client.target(baseUrl)
                .path("{country}/{postalCode}")
                .resolveTemplate("country", countryCode)
                .resolveTemplate("postalCode", postalCode)
                .request(MediaType.APPLICATION_JSON)
                .get()) {
            if (response.getStatus() == Response.Status.NOT_FOUND.getStatusCode()) {
                return Optional.empty();
            }
            if (response.getStatus() != Response.Status.OK.getStatusCode()) {
                throw new ExternalServiceException("Postal code provider answered " + response.getStatus(), null);
            }
            return Optional.of(toDomain(response.readEntity(ProviderResponse.class)));
        } catch (ProcessingException e) {
            throw new ExternalServiceException("Postal code provider call failed", e);
        }
    }

    @Override
    public void close() {
        client.close();
    }

    private static PostalCode toDomain(ProviderResponse body) {
        if (body == null || body.country() == null || body.postCode() == null || body.places() == null
                || body.places().stream().anyMatch(Objects::isNull)) {
            throw new ExternalServiceException("Postal code provider returned an unusable body", null);
        }
        List<PostalCode.Place> places = body.places().stream()
                .map(p -> new PostalCode.Place(p.name(), p.state(), p.latitude(), p.longitude()))
                .toList();
        return new PostalCode(body.countryCode(), body.country(), body.postCode(), places);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ProviderResponse(
            @JsonProperty("country abbreviation") String countryCode,
            String country,
            @JsonProperty("post code") String postCode,
            List<ProviderPlace> places) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ProviderPlace(
            @JsonProperty("place name") String name,
            String state,
            String latitude,
            String longitude) {}
}
