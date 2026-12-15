package com.example.users.infrastructure.web.config;

import com.example.users.infrastructure.web.controller.AddressController;
import com.example.users.infrastructure.web.controller.CountryController;
import com.example.users.infrastructure.web.controller.UserController;
import com.example.users.infrastructure.web.exception.ConstraintViolationExceptionMapper;
import com.example.users.infrastructure.web.exception.DataIntegrityViolationExceptionMapper;
import com.example.users.infrastructure.web.exception.EntityNotFoundExceptionMapper;
import com.example.users.infrastructure.web.exception.ExternalServiceExceptionMapper;
import com.example.users.infrastructure.web.exception.GenericExceptionMapper;
import com.example.users.infrastructure.web.exception.JsonProcessingExceptionMapper;
import com.example.users.infrastructure.web.exception.WebApplicationExceptionMapper;
import io.swagger.v3.jaxrs2.integration.resources.OpenApiResource;
import io.swagger.v3.oas.integration.SwaggerConfiguration;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.ServerProperties;

import java.util.Set;

public class JerseyConfig extends ResourceConfig {

    // Classes are registered explicitly: Jersey's package scanning may not read Java 25 bytecode.
    public JerseyConfig() {
        register(UserController.class);
        register(AddressController.class);
        register(CountryController.class);
        register(openApiResource());

        // Without Jackson's own mappers, so ours produce the error JSON.
        register(JacksonFeature.withoutExceptionMappers());
        register(ObjectMapperProvider.class);

        register(EntityNotFoundExceptionMapper.class);
        register(ConstraintViolationExceptionMapper.class);
        register(JsonProcessingExceptionMapper.class);
        register(DataIntegrityViolationExceptionMapper.class);
        register(ExternalServiceExceptionMapper.class);
        register(WebApplicationExceptionMapper.class);
        register(GenericExceptionMapper.class);

        // Keep the validation message as a ConstraintViolationException for our mapper.
        property(ServerProperties.BV_SEND_ERROR_IN_RESPONSE, false);
        property(ServerProperties.WADL_FEATURE_DISABLE, true);
    }

    private static OpenApiResource openApiResource() {
        OpenAPI openApi = new OpenAPI()
                .info(new Info().title("Users API").version("v1"))
                .addServersItem(new Server().url("/api"));
        SwaggerConfiguration config = new SwaggerConfiguration()
                .openAPI(openApi)
                .resourceClasses(Set.of(UserController.class.getName(), AddressController.class.getName(),
                        CountryController.class.getName()));
        OpenApiResource resource = new OpenApiResource();
        resource.openApiConfiguration(config);
        return resource;
    }
}
