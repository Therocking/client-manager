package com.example.users.infrastructure.web.exception;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.Instant;
import java.util.Map;

/** Builds the {status, error, message, timestamp} JSON shared by every exception mapper. */
final class ErrorResponse {

    private ErrorResponse() {}

    static Response response(int status, String message) {
        Response.Status known = Response.Status.fromStatusCode(status);
        String reason = known != null ? known.getReasonPhrase() : "Error";
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of(
                        "status", status,
                        "error", reason,
                        "message", message,
                        "timestamp", Instant.now().toString()
                ))
                .build();
    }
}
