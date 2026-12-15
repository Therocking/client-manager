package com.example.users.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

class AddressIntegrationTest extends AbstractIntegrationTest {

    private String userId;
    private String addresses;

    @BeforeEach
    void createUser() throws Exception {
        HttpResponse<String> created = send("POST", "/api/v1/users", """
                {"firstname":"Alice","lastname":"Test","email":"alice%s@example.com"}
                """.formatted(System.nanoTime()));
        assertThat(created.statusCode()).isEqualTo(201);
        userId = json(created).get("id").asText();
        addresses = "/api/v1/users/" + userId + "/addresses";
    }

    @Test
    void addAndDeleteAddress() throws Exception {
        HttpResponse<String> created = send("POST", addresses, """
                {"street":"123 Main St","city":"Springfield","country":"US","zip":"12345"}
                """);
        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(json(created).get("id").asText()).isNotBlank();
        assertThat(json(created).get("userId").asText()).isEqualTo(userId);
        assertThat(userAddresses()).containsExactly(json(created));

        assertThat(send("DELETE", addresses + "/" + json(created).get("id").asText()).statusCode()).isEqualTo(204);
        assertThat(userAddresses()).isEmpty();
    }

    @Test
    void updateAddress() throws Exception {
        HttpResponse<String> created = send("POST", addresses, """
                {"street":"Old St","city":"OldCity","country":"US","zip":"00000"}
                """);
        assertThat(created.statusCode()).isEqualTo(201);

        HttpResponse<String> updated = send("PUT", addresses + "/" + json(created).get("id").asText(), """
                {"street":"New St","city":"NewCity","country":"CA","zip":"99999"}
                """);
        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(json(updated).get("street").asText()).isEqualTo("New St");
        assertThat(json(updated).get("city").asText()).isEqualTo("NewCity");
        assertThat(userAddresses()).containsExactly(json(updated));
    }

    @Test
    void addAddress_validationFails() throws Exception {
        assertError(send("POST", addresses, """
                {"street":"","city":"","country":"","zip":""}
                """), 400);
    }

    @Test
    void addAddress_missingBody() throws Exception {
        assertError(send("POST", addresses, ""), 400);
    }

    private JsonNode userAddresses() throws Exception {
        return json(send("GET", "/api/v1/users/" + userId)).get("addresses");
    }
}
