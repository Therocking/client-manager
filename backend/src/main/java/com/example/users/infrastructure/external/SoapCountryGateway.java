package com.example.users.infrastructure.external;

import com.example.users.domain.gateway.CountryGateway;
import com.example.users.domain.gateway.ExternalServiceException;
import com.example.users.domain.model.Country;
import com.example.users.infrastructure.external.soap.CountryInfoService;
import com.example.users.infrastructure.external.soap.CountryInfoServiceSoapType;
import com.example.users.infrastructure.external.soap.TCountryInfo;
import com.example.users.infrastructure.external.soap.TLanguage;
import jakarta.xml.ws.BindingProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Component
public class SoapCountryGateway implements CountryGateway {

    private static final int CONNECT_TIMEOUT_MS = 5_000;
    private static final int REQUEST_TIMEOUT_MS = 10_000;

    // The service is built once from the classpath WSDL; ports are not thread-safe, so each call gets its own.
    private final CountryInfoService service = new CountryInfoService();
    private final String endpointUrl;

    public SoapCountryGateway(@Value("${external.country-info.url}") String endpointUrl) {
        this.endpointUrl = endpointUrl;
    }

    @Override
    public Optional<Country> find(String isoCode) {
        TCountryInfo info;
        try {
            info = newPort().fullCountryInfo(isoCode.toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            // The JAX-WS runtime throws non-WebServiceException types (e.g. IllegalArgumentException) on malformed faults.
            throw new ExternalServiceException("Country provider call failed", e);
        }
        if (info == null) {
            throw new ExternalServiceException("Country provider returned an empty body", null);
        }
        if (info.getSISOCode() == null || info.getSISOCode().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(toDomain(info));
    }

    private CountryInfoServiceSoapType newPort() {
        CountryInfoServiceSoapType port = service.getCountryInfoServiceSoap();
        BindingProvider provider = (BindingProvider) port;
        provider.getRequestContext().put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, endpointUrl);
        provider.getRequestContext().put("com.sun.xml.ws.connect.timeout", CONNECT_TIMEOUT_MS);
        provider.getRequestContext().put("com.sun.xml.ws.request.timeout", REQUEST_TIMEOUT_MS);
        return port;
    }

    private static Country toDomain(TCountryInfo info) {
        if (info.getLanguages() == null || info.getLanguages().getTLanguage().stream().anyMatch(Objects::isNull)) {
            throw new ExternalServiceException("Country provider returned an unusable body", null);
        }
        List<Country.Language> languages = info.getLanguages().getTLanguage().stream()
                .map((TLanguage l) -> new Country.Language(l.getSISOCode(), l.getSName()))
                .toList();
        return new Country(info.getSISOCode(), info.getSName(), info.getSCapitalCity(), info.getSPhoneCode(),
                info.getSContinentCode(), info.getSCurrencyISOCode(), info.getSCountryFlag(), languages);
    }
}
