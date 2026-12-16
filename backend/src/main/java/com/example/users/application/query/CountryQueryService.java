package com.example.users.application.query;

import com.example.users.domain.gateway.CountryGateway;
import com.example.users.domain.gateway.PostalCodeGateway;
import com.example.users.domain.model.Country;
import com.example.users.domain.model.PostalCode;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CountryQueryService {

    private final CountryGateway countryGateway;
    private final PostalCodeGateway postalCodeGateway;

    public Country findCountry(String isoCode) {
        return countryGateway.find(isoCode)
                .orElseThrow(() -> new EntityNotFoundException("Country not found: " + isoCode));
    }

    public PostalCode findPostalCode(String countryCode, String postalCode) {
        return postalCodeGateway.find(countryCode, postalCode)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Postal code not found: " + countryCode + "/" + postalCode));
    }
}
