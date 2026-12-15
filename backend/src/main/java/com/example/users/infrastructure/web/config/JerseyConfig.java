package com.example.users.infrastructure.web.config;

import com.example.users.infrastructure.web.controller.AddressController;
import com.example.users.infrastructure.web.controller.UserController;
import com.example.users.infrastructure.web.exception.ConstraintViolationExceptionMapper;
import com.example.users.infrastructure.web.exception.DataIntegrityViolationExceptionMapper;
import com.example.users.infrastructure.web.exception.EntityNotFoundExceptionMapper;
import com.example.users.infrastructure.web.exception.GenericExceptionMapper;
import com.example.users.infrastructure.web.exception.JsonProcessingExceptionMapper;
import com.example.users.infrastructure.web.exception.WebApplicationExceptionMapper;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.ServerProperties;

public class JerseyConfig extends ResourceConfig {

    // Classes are registered explicitly: Jersey's package scanning may not read Java 25 bytecode.
    public JerseyConfig() {
        register(UserController.class);
        register(AddressController.class);

        // Without Jackson's own mappers, so ours produce the error JSON.
        register(JacksonFeature.withoutExceptionMappers());
        register(ObjectMapperProvider.class);

        register(EntityNotFoundExceptionMapper.class);
        register(ConstraintViolationExceptionMapper.class);
        register(JsonProcessingExceptionMapper.class);
        register(DataIntegrityViolationExceptionMapper.class);
        register(WebApplicationExceptionMapper.class);
        register(GenericExceptionMapper.class);

        // Keep the validation message as a ConstraintViolationException for our mapper.
        property(ServerProperties.BV_SEND_ERROR_IN_RESPONSE, false);
        property(ServerProperties.WADL_FEATURE_DISABLE, true);
    }
}
