package com.example.users.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

class UserIntegrationTest extends AbstractIntegrationTest {

    private static final String USERS = "/api/v1/users";

    @Test
    void createAndListUsers() throws Exception {
        HttpResponse<String> created = send("POST", USERS, """
                {"firstname":"Jane","lastname":"Doe","email":"jane@example.com","photo":null}
                """);
        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(json(created).fieldNames()).toIterable()
                .containsExactlyInAnyOrder("id", "firstname", "lastname", "email", "photo", "addresses");
        assertThat(json(created).get("id").asText()).isNotBlank();
        assertThat(json(created).get("email").asText()).isEqualTo("jane@example.com");

        HttpResponse<String> list = send("GET", USERS);
        assertThat(list.statusCode()).isEqualTo(200);
        assertThat(json(list).isArray()).isTrue();
        assertThat(json(list)).isNotEmpty();
    }

    @Test
    void getUserById_notFound() throws Exception {
        assertError(send("GET", USERS + "/00000000-0000-0000-0000-000000000000"), 404);
    }

    @Test
    void createUser_validationFails() throws Exception {
        HttpResponse<String> response = send("POST", USERS, """
                {"firstname":"","lastname":"","email":"not-an-email"}
                """);
        assertError(response, 400);
        assertThat(json(response).get("message").asText().split(", "))
                .hasSize(3)
                .anyMatch(m -> m.startsWith("firstname: "))
                .anyMatch(m -> m.startsWith("lastname: "))
                .anyMatch(m -> m.startsWith("email: "));
    }

    @Test
    void updateAndDeleteUser() throws Exception {
        HttpResponse<String> created = send("POST", USERS, """
                {"firstname":"Tom","lastname":"Smith","email":"tom@example.com"}
                """);
        assertThat(created.statusCode()).isEqualTo(201);
        String user = USERS + "/" + json(created).get("id").asText();

        HttpResponse<String> updated = send("PUT", user, """
                {"firstname":"Thomas","lastname":"Smith","email":"tom@example.com"}
                """);
        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(json(updated).get("firstname").asText()).isEqualTo("Thomas");
        assertThat(json(send("GET", user)).get("firstname").asText()).isEqualTo("Thomas");

        assertThat(send("DELETE", user).statusCode()).isEqualTo(204);
        assertError(send("GET", user), 404);
    }

    @Test
    void duplicateEmail_conflicts() throws Exception {
        String first = """
                {"firstname":"Ann","lastname":"One","email":"ann@example.com"}
                """;
        String second = """
                {"firstname":"Bob","lastname":"Two","email":"bob@example.com"}
                """;
        assertThat(send("POST", USERS, first).statusCode()).isEqualTo(201);
        String bob = USERS + "/" + json(send("POST", USERS, second)).get("id").asText();

        HttpResponse<String> response = send("POST", USERS, first);
        assertError(response, 409);
        assertThat(json(response).get("message").asText()).doesNotContainIgnoringCase("constraint", "sql", "users_");
        assertError(send("PUT", bob, first), 409);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "{\"firstname\": \"Jane", "{\"firstname\":{}}", "[]"})
    void malformedJson_isBadRequest(String body) throws Exception {
        HttpResponse<String> response = send("POST", USERS, body);
        assertError(response, 400);
        assertThat(json(response).get("message").asText()).doesNotContain("com.", "jackson", "line:");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null"})
    void missingBody_isBadRequest(String body) throws Exception {
        assertError(send("POST", USERS, body), 400);
    }

    @Test
    void unknownPath_notFound() throws Exception {
        assertError(send("GET", "/api/v1/nope"), 404);
    }

    @Test
    void wadl_notExposed() throws Exception {
        assertError(send("GET", "/api/application.wadl"), 404);
    }

    @Test
    void unsupportedMethod_notAllowed() throws Exception {
        HttpResponse<String> response = send("DELETE", USERS);
        assertError(response, 405);
        assertThat(response.headers().firstValue("Allow").orElse("").split(",\\s*"))
                .contains("GET", "POST")
                .doesNotContain("DELETE");
    }

    @Test
    void corsPreflight_allowsConfiguredOriginOnly() throws Exception {
        HttpResponse<String> allowed = preflight(ALLOWED_ORIGIN);
        assertThat(allowed.statusCode()).isEqualTo(200);
        assertThat(allowed.headers().firstValue("Access-Control-Allow-Origin")).hasValue(ALLOWED_ORIGIN);
        assertThat(allowed.headers().firstValue("Access-Control-Allow-Methods")).hasValue("GET,POST,PUT,DELETE,OPTIONS");

        assertThat(preflight("http://evil.example").headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
    }

    private static HttpResponse<String> preflight(String origin) throws Exception {
        return send(request(USERS)
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "PUT")
                .header("Access-Control-Request-Headers", "content-type")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()));
    }
}
