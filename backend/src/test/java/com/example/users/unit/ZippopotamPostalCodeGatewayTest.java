package com.example.users.unit;

import com.example.users.domain.gateway.ExternalServiceException;
import com.example.users.domain.model.PostalCode;
import com.example.users.infrastructure.external.ZippopotamPostalCodeGateway;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.net.ConnectException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ZippopotamPostalCodeGatewayTest {

    private static final String BEVERLY_HILLS = """
            {"country": "United States", "country abbreviation": "US", "post code": "90210", "places": [
              {"place name": "Beverly Hills", "longitude": "-118.4065", "latitude": "34.0901",
               "state": "California", "state abbreviation": "CA"}]}""";

    private HttpServer provider;
    private ZippopotamPostalCodeGateway gateway;
    private volatile int status;
    private volatile String body;
    private volatile String requestedUri;

    @BeforeEach
    void startProvider() throws Exception {
        provider = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        provider.createContext("/", exchange -> {
            requestedUri = exchange.getRequestURI().toString();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        provider.start();
        gateway = new ZippopotamPostalCodeGateway(baseUrl());
    }

    @AfterEach
    void stopProvider() {
        gateway.close();
        provider.stop(0);
    }

    @Test
    void find_knownCode() {
        answer(200, BEVERLY_HILLS);

        assertThat(gateway.find("us", "90210")).hasValueSatisfying(found -> {
            assertThat(found.countryCode()).isEqualTo("US");
            assertThat(found.country()).isEqualTo("United States");
            assertThat(found.postalCode()).isEqualTo("90210");
            assertThat(found.places()).containsExactly(
                    new PostalCode.Place("Beverly Hills", "California", "34.0901", "-118.4065"));
        });
        assertThat(requestedUri).isEqualTo("/us/90210");
    }

    @Test
    void find_encodesPathValues() {
        answer(404, "{}");

        gateway.find("gb", "a b/../c?d#e%2F{f}");

        assertThat(requestedUri).isEqualTo("/gb/a%20b%2F..%2Fc%3Fd%23e%252F%7Bf%7D");
    }

    @Test
    void find_unknownCode() {
        answer(404, "{}");

        assertThat(gateway.find("us", "00000")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {204, 400, 429, 500, 503})
    void find_unexpectedStatus(int providerStatus) {
        answer(providerStatus, "");

        assertThatThrownBy(() -> gateway.find("us", "90210"))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessageContaining(String.valueOf(providerStatus));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{", "<html></html>", "[]", "{}",
            "{\"country abbreviation\": \"US\", \"post code\": \"90210\", \"places\": [{\"place name\": \"Beverly Hills\"}]}",
            "{\"country\": \"United States\", \"country abbreviation\": \"US\", \"places\": [{\"place name\": \"Beverly Hills\"}]}",
            "{\"country\": \"United States\", \"country abbreviation\": \"US\", \"post code\": \"90210\", \"places\": null}",
            "{\"country\": \"United States\", \"country abbreviation\": \"US\", \"post code\": \"90210\", \"places\": [null]}"})
    void find_unusableBody(String providerBody) {
        answer(200, providerBody);

        assertThatThrownBy(() -> gateway.find("us", "90210")).isInstanceOf(ExternalServiceException.class);
    }

    @Test
    void find_connectionRefused() {
        provider.stop(0);

        assertThatThrownBy(() -> gateway.find("us", "90210"))
                .isInstanceOf(ExternalServiceException.class)
                .hasRootCauseInstanceOf(ConnectException.class);
    }

    @Test
    void contextShutdown_closesTheClient() {
        ZippopotamPostalCodeGateway bean;
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(
                    new MapPropertySource("test", Map.of("external.postal-code.url", baseUrl())));
            context.register(ZippopotamPostalCodeGateway.class);
            context.refresh();
            bean = context.getBean(ZippopotamPostalCodeGateway.class);
            answer(404, "{}");
            assertThat(bean.find("us", "00000")).isEmpty();
        }

        assertThatThrownBy(() -> bean.find("us", "00000")).isInstanceOf(IllegalStateException.class);
    }

    private void answer(int status, String body) {
        this.status = status;
        this.body = body;
    }

    private String baseUrl() {
        return "http://localhost:" + provider.getAddress().getPort();
    }
}
