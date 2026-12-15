package com.example.users.infrastructure.web.exception;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class JsonProcessingExceptionMapper implements ExceptionMapper<JsonProcessingException> {

    @Override
    public Response toResponse(JsonProcessingException ex) {
        // A parser as processor means the request body was unreadable; anything else is a server-side failure.
        if (ex.getProcessor() instanceof JsonParser) {
            return ErrorResponse.response(400, "Malformed JSON request");
        }
        return new GenericExceptionMapper().toResponse(ex);
    }
}
