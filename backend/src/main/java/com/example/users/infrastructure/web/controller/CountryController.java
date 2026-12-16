package com.example.users.infrastructure.web.controller;

import com.example.users.application.query.CountryQueryService;
import com.example.users.infrastructure.web.dto.response.CountryResponse;
import com.example.users.infrastructure.web.dto.response.PostalCodeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@Path("/v1/countries")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
@Tag(name = "Countries")
public class CountryController {

    private final CountryQueryService countryQueryService;

    @GET
    @Path("/{isoCode}")
    @Operation(summary = "Get country information from an external public SOAP service")
    public CountryResponse findCountry(@PathParam("isoCode") @Pattern(regexp = "[A-Za-z]{2}") String isoCode) {
        return CountryResponse.from(countryQueryService.findCountry(isoCode));
    }

    @GET
    @Path("/{isoCode}/postal-codes/{postalCode}")
    @Operation(summary = "Look up a postal code in an external public service")
    public PostalCodeResponse findPostalCode(
            @PathParam("isoCode") @Pattern(regexp = "[A-Za-z]{2}") String isoCode,
            @PathParam("postalCode") @Pattern(regexp = "[A-Za-z0-9 -]{1,10}") String postalCode) {
        return PostalCodeResponse.from(countryQueryService.findPostalCode(isoCode, postalCode));
    }
}
