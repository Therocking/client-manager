package com.example.users.domain.gateway;

import com.example.users.domain.model.Country;

import java.util.Optional;

public interface CountryGateway {

    /** Empty when the provider does not know the country; throws ExternalServiceException on any other failure. */
    Optional<Country> find(String isoCode);
}
