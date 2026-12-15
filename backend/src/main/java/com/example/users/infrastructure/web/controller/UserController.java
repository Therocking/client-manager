package com.example.users.infrastructure.web.controller;

import com.example.users.application.command.CreateUserCommand;
import com.example.users.application.command.UpdateUserCommand;
import com.example.users.application.command.UserCommandService;
import com.example.users.application.query.UserQueryService;
import com.example.users.infrastructure.web.dto.request.CreateUserRequest;
import com.example.users.infrastructure.web.dto.request.UpdateUserRequest;
import com.example.users.infrastructure.web.dto.response.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@Path("/v1/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
@Tag(name = "Users")
public class UserController {

    private final UserCommandService userCommandService;
    private final UserQueryService userQueryService;

    @GET
    @Operation(summary = "List all users")
    public List<UserResponse> list() {
        return userQueryService.findAll().stream()
                .map(UserResponse::from)
                .toList();
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Get user by ID")
    public UserResponse get(@PathParam("id") UUID id) {
        return UserResponse.from(userQueryService.findById(id));
    }

    @POST
    @Operation(summary = "Create a user")
    public Response create(@NotNull @Valid CreateUserRequest req) {
        UserResponse created = UserResponse.from(userCommandService.create(
                new CreateUserCommand(req.firstname(), req.lastname(), req.email(), req.photo())
        ));
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    @Operation(summary = "Update a user")
    public UserResponse update(@PathParam("id") UUID id, @NotNull @Valid UpdateUserRequest req) {
        return UserResponse.from(userCommandService.update(
                new UpdateUserCommand(id, req.firstname(), req.lastname(), req.email(), req.photo())
        ));
    }

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Delete a user")
    public Response delete(@PathParam("id") UUID id) {
        userCommandService.delete(id);
        return Response.noContent().build();
    }
}
