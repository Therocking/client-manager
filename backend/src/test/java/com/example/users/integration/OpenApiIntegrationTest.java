package com.example.users.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiIntegrationTest extends AbstractIntegrationTest {

    @Test
    void openApiDocument_describesEveryResource() throws Exception {
        HttpResponse<String> response = send("GET", "/api/openapi.json");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type").orElse("")).startsWith("application/json");

        JsonNode document = json(response);
        assertThat(document.at("/servers/0/url").asText()).isEqualTo("/api");
        assertThat(document.get("paths").fieldNames()).toIterable().containsExactlyInAnyOrder(
                "/v1/users",
                "/v1/users/{id}",
                "/v1/users/{userId}/addresses",
                "/v1/users/{userId}/addresses/{addressId}",
                "/v1/countries/{isoCode}",
                "/v1/countries/{isoCode}/postal-codes/{postalCode}");
        assertThat(document.at("/paths/~1v1~1users/get/summary").asText()).isEqualTo("List all users");
        assertThat(document.at("/components/schemas").fieldNames()).toIterable()
                .contains("CreateUserRequest", "UpdateUserRequest", "AddressRequest", "UserResponse", "PostalCodeResponse",
                        "CountryResponse");
        // Serialized nulls would break Swagger UI.
        assertThat(response.body()).doesNotContain(":null");
    }
}
