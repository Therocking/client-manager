package com.example.users.infrastructure.web.exception;

import org.springframework.dao.DataIntegrityViolationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class DataIntegrityViolationExceptionMapper implements ExceptionMapper<DataIntegrityViolationException> {

    @Override
    public Response toResponse(DataIntegrityViolationException ex) {
        return ErrorResponse.response(409, "Request conflicts with existing data");
    }
}
