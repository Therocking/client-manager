package com.example.users.integration;

import com.example.users.infrastructure.web.config.WebAppInitializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.grizzly.http.server.NetworkListener;
import org.glassfish.grizzly.servlet.WebappContext;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** Boots the application through its own WebAppInitializer on an in-process server. */
@Testcontainers(disabledWithoutDocker = true)
abstract class AbstractIntegrationTest {

    static final String ALLOWED_ORIGIN = "http://localhost:8081";

    // Grizzly stalls on the HTTP/2 upgrade request the client sends by default.
    private static final HttpClient HTTP = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
    private static final ObjectMapper JSON = new ObjectMapper();

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    /** Stands in for the external postal code API, so no test can reach the live one. */
    static com.sun.net.httpserver.HttpServer postalCodeProvider;

    /** Stands in for the external SOAP country service, so no test can reach the live one. */
    static com.sun.net.httpserver.HttpServer countryProvider;

    private static HttpServer server;
    private static WebappContext webapp;

    @BeforeAll
    static void startServer() throws Exception {
        System.setProperty("DB_HOST", postgres.getHost());
        System.setProperty("DB_PORT", postgres.getFirstMappedPort().toString());
        System.setProperty("DB_NAME", postgres.getDatabaseName());
        System.setProperty("DB_USER", postgres.getUsername());
        System.setProperty("DB_PASSWORD", postgres.getPassword());
        System.setProperty("CORS_ALLOWED_ORIGINS", "http://localhost," + ALLOWED_ORIGIN);

        postalCodeProvider = startProvider();
        System.setProperty("POSTAL_CODE_API_URL", "http://localhost:" + postalCodeProvider.getAddress().getPort());
        countryProvider = startProvider();
        System.setProperty("COUNTRY_INFO_URL", "http://localhost:" + countryProvider.getAddress().getPort());

        server = new HttpServer();
        server.addListener(new NetworkListener("http", "localhost", 0));
        webapp = new WebappContext("users");
        new WebAppInitializer().onStartup(webapp);
        webapp.deploy(server);
        server.start();
    }

    @AfterAll
    static void stopServer() {
        webapp.undeploy();
        server.shutdownNow();
        postalCodeProvider.stop(0);
        countryProvider.stop(0);
    }

    private static com.sun.net.httpserver.HttpServer startProvider() throws IOException {
        com.sun.net.httpserver.HttpServer provider = com.sun.net.httpserver.HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        provider.start();
        return provider;
    }

    static HttpRequest.Builder request(String path) {
        int port = server.getListeners().iterator().next().getPort();
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    static HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    static HttpResponse<String> send(String method, String path, String json) throws Exception {
        return send(request(path)
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json)));
    }

    static HttpResponse<String> send(String method, String path) throws Exception {
        return send(request(path).method(method, HttpRequest.BodyPublishers.noBody()));
    }

    static JsonNode json(HttpResponse<String> response) throws Exception {
        return JSON.readTree(response.body());
    }

    static void assertError(HttpResponse<String> response, int status) throws Exception {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/json");
        JsonNode body = json(response);
        assertThat(body.fieldNames()).toIterable()
                .containsExactlyInAnyOrder("status", "error", "message", "timestamp");
        assertThat(body.get("status").asInt()).isEqualTo(status);
    }
}
