package com.example.users.domain.gateway;

import com.example.users.domain.model.PostalCode;

import java.util.Optional;

public interface PostalCodeGateway {

    /** Empty when the provider does not know the postal code; throws ExternalServiceException on any other failure. */
    Optional<PostalCode> find(String countryCode, String postalCode);
}
