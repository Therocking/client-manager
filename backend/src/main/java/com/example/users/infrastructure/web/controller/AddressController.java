package com.example.users.infrastructure.web.controller;

import com.example.users.application.command.AddAddressCommand;
import com.example.users.application.command.AddressCommandService;
import com.example.users.application.command.UpdateAddressCommand;
import com.example.users.infrastructure.web.dto.request.AddressRequest;
import com.example.users.infrastructure.web.dto.response.AddressResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Path("/v1/users/{userId}/addresses")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
@Tag(name = "Addresses")
public class AddressController {

    private final AddressCommandService addressCommandService;

    @POST
    @Operation(summary = "Add an address to a user")
    public Response add(@PathParam("userId") UUID userId, @NotNull @Valid AddressRequest req) {
        AddressResponse created = AddressResponse.from(addressCommandService.add(
                new AddAddressCommand(userId, req.street(), req.city(), req.country(), req.zip())
        ));
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @PUT
    @Path("/{addressId}")
    @Operation(summary = "Update an address")
    public AddressResponse update(
            @PathParam("userId") UUID userId,
            @PathParam("addressId") UUID addressId,
            @NotNull @Valid AddressRequest req) {
        return AddressResponse.from(addressCommandService.update(
                new UpdateAddressCommand(addressId, userId, req.street(), req.city(), req.country(), req.zip())
        ));
    }

    @DELETE
    @Path("/{addressId}")
    @Operation(summary = "Delete an address")
    public Response delete(@PathParam("userId") UUID userId, @PathParam("addressId") UUID addressId) {
        addressCommandService.delete(userId, addressId);
        return Response.noContent().build();
    }
}
