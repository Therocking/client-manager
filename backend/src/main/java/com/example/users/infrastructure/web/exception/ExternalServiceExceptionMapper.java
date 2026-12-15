package com.example.users.infrastructure.web.exception;

import com.example.users.domain.gateway.ExternalServiceException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Provider
public class ExternalServiceExceptionMapper implements ExceptionMapper<ExternalServiceException> {

    private static final Logger log = LoggerFactory.getLogger(ExternalServiceExceptionMapper.class);

    @Override
    public Response toResponse(ExternalServiceException ex) {
        log.error("External service failure", ex);
        return ErrorResponse.response(502, "External service unavailable");
    }
}
