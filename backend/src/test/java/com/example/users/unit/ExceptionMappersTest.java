package com.example.users.unit;

import com.example.users.domain.gateway.ExternalServiceException;
import com.example.users.infrastructure.web.dto.request.CreateUserRequest;
import com.example.users.infrastructure.web.exception.ConstraintViolationExceptionMapper;
import com.example.users.infrastructure.web.exception.DataIntegrityViolationExceptionMapper;
import com.example.users.infrastructure.web.exception.EntityNotFoundExceptionMapper;
import com.example.users.infrastructure.web.exception.ExternalServiceExceptionMapper;
import com.example.users.infrastructure.web.exception.GenericExceptionMapper;
import com.example.users.infrastructure.web.exception.JsonProcessingExceptionMapper;
import com.example.users.infrastructure.web.exception.WebApplicationExceptionMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.ws.rs.NotAllowedException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class ExceptionMappersTest {

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void entityNotFound_is404WithItsMessage() {
        Response response = new EntityNotFoundExceptionMapper().toResponse(new EntityNotFoundException("User not found: 1"));

        assertError(response, 404, "Not Found", "User not found: 1");
    }

    @Test
    void constraintViolation_is400WithFieldMessages() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            var violations = factory.getValidator().validate(new CreateUserRequest("", "Doe", "not-an-email", null));

            Response response = new ConstraintViolationExceptionMapper().toResponse(new ConstraintViolationException(violations));

            String[] messages = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .sorted()
                    .toArray(String[]::new);
            assertThat(messages).hasSize(2);
            assertError(response, 400, "Bad Request", String.join(", ", messages));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "{\"firstname\":\"Jane", "{\"firstname\":{}}", "[]"})
    void unreadableJson_is400WithoutInternals(String body) {
        JsonProcessingException ex = catchThrowableOfType(JsonProcessingException.class,
                () -> json.readValue(body, CreateUserRequest.class));

        Response response = new JsonProcessingExceptionMapper().toResponse(ex);

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(body(response).get("message").toString()).doesNotContain("com.", "line:");
    }

    @Test
    void jsonSerializationFailure_is500() {
        JsonProcessingException noSerializer = catchThrowableOfType(JsonProcessingException.class,
                () -> json.writeValueAsString(new Object()));
        JsonProcessingException failingGetter = catchThrowableOfType(JsonProcessingException.class,
                () -> json.writeValueAsString(new FailingGetter()));

        assertError(new JsonProcessingExceptionMapper().toResponse(noSerializer),
                500, "Internal Server Error", "Internal server error");
        assertError(new JsonProcessingExceptionMapper().toResponse(failingGetter),
                500, "Internal Server Error", "Internal server error");
    }

    @Test
    void dataIntegrityViolation_is409WithoutInternals() {
        Response response = new DataIntegrityViolationExceptionMapper()
                .toResponse(new DataIntegrityViolationException("duplicate key users_email_key"));

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(body(response).get("message").toString()).isNotBlank().doesNotContain("users_email_key");
    }

    @Test
    void externalServiceFailure_is502WithoutInternals() {
        Response response = new ExternalServiceExceptionMapper()
                .toResponse(new ExternalServiceException("secret detail", new IllegalStateException("secret cause")));

        assertError(response, 502, "Bad Gateway", "External service unavailable");
    }

    @Test
    void webApplicationException_keepsItsStatus() {
        Response response = new WebApplicationExceptionMapper().toResponse(new NotAllowedException("GET"));

        assertError(response, 405, "Method Not Allowed", "HTTP 405 Method Not Allowed");
    }

    @Test
    void anythingElse_is500WithoutInternals() {
        Response response = new GenericExceptionMapper().toResponse(new IllegalStateException("secret detail"));

        assertError(response, 500, "Internal Server Error", "Internal server error");
    }

    private static void assertError(Response response, int status, String error, String message) {
        assertThat(response.getStatus()).isEqualTo(status);
        assertThat(response.getMediaType()).isEqualTo(MediaType.APPLICATION_JSON_TYPE);
        assertThat(body(response))
                .containsOnlyKeys("status", "error", "message", "timestamp")
                .containsEntry("status", status)
                .containsEntry("error", error)
                .containsEntry("message", message);
        assertThat(Instant.parse(body(response).get("timestamp").toString())).isBeforeOrEqualTo(Instant.now());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> body(Response response) {
        return (Map<String, Object>) response.getEntity();
    }

    public static class FailingGetter {
        public String getValue() {
            throw new IllegalStateException("lazy loading failed");
        }
    }
}
