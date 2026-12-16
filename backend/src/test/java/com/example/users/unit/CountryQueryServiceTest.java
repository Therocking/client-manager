package com.example.users.unit;

import com.example.users.application.query.CountryQueryService;
import com.example.users.domain.gateway.CountryGateway;
import com.example.users.domain.gateway.ExternalServiceException;
import com.example.users.domain.gateway.PostalCodeGateway;
import com.example.users.domain.model.Country;
import com.example.users.domain.model.PostalCode;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CountryQueryServiceTest {

    @Mock
    CountryGateway countryGateway;

    @Mock
    PostalCodeGateway postalCodeGateway;

    @InjectMocks
    CountryQueryService service;

    @Test
    void findCountry_returnsIt() {
        Country country = new Country("DO", "Dominican Republic", "Santo Domingo", "1809", "AM", "DOP", "flag", List.of());
        when(countryGateway.find("do")).thenReturn(Optional.of(country));

        assertThat(service.findCountry("do")).isSameAs(country);
    }

    @Test
    void findCountry_unknownCountry() {
        when(countryGateway.find("zz")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findCountry("zz"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("zz");
    }

    @Test
    void findCountry_providerFailureIsNotHidden() {
        ExternalServiceException failure = new ExternalServiceException("down", null);
        when(countryGateway.find("do")).thenThrow(failure);

        assertThatThrownBy(() -> service.findCountry("do")).isSameAs(failure);
    }

    @Test
    void findPostalCode_returnsIt() {
        PostalCode postalCode = new PostalCode("US", "United States", "90210", List.of());
        when(postalCodeGateway.find("us", "90210")).thenReturn(Optional.of(postalCode));

        assertThat(service.findPostalCode("us", "90210")).isSameAs(postalCode);
    }

    @Test
    void findPostalCode_unknownCode() {
        when(postalCodeGateway.find("us", "00000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findPostalCode("us", "00000"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("00000");
    }

    @Test
    void findPostalCode_providerFailureIsNotHidden() {
        ExternalServiceException failure = new ExternalServiceException("down", null);
        when(postalCodeGateway.find("us", "90210")).thenThrow(failure);

        assertThatThrownBy(() -> service.findPostalCode("us", "90210")).isSameAs(failure);
    }
}
